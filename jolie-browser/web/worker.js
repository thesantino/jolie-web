/*
 * Copyright (C) 2026 Santino Paja
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301  USA
 */

/*
 * The Web Worker that runs one Jolie program. It loads the compiled interpreter (classes.js, or
 * classes.wasm in the WebAssembly build, built by TeaVM from jolie.JolieJS), and connects it to the
 * page: output, standard input, the persistent files (OPFS) and the virtual network.
 *
 * Messages from the page:
 *   start { name, source, node, relay, dir, stackTraces, diagnostics, keepEmbedded }   run a program;
 *                                         dir: its working directory (default "/"); stackTraces: logged
 *                                         errors include their stack trace; diagnostics, keepEmbedded:
 *                                         see jolie.compat.LocalChannelReference (all for diagnostics)
 *   exec { name, args, dir, port, node, relay }   run the jolie command as a process of another
 *                                         program (see processes.js): output and exit code go to port
 *   procEnded { id, code, error }         a process of this program was terminated, or failed
 *   stop                                  stop the program
 *   stdin { text } | stdinEof             standard input
 *   parse { id, source } | probe { id } | probeThreads   tools (answered with reply)
 *   listenResult | connectResult | incoming | peerGone   virtual network (see the router in index.html)
 *
 * Messages to the page:
 *   ready { times }      the interpreter is loaded; times: see below
 *   started { times }    the program is starting
 *   exited { name }      the program has ended and its file changes are saved
 *   out { text }         output: standard output, standard error ("[err] "), log ("[level] ")
 *   reply { id, text }   the answer to a tool request
 *   listen | unlisten | connect   virtual network requests, answered by the page
 *   spawn { id, args, dir, port } | kill { id }   processes of this program (see processes.js)
 *
 * Times are milliseconds since the worker was created (performance.now() in a worker), so the page
 * and the benchmarks can tell where startup time goes. ready's times also says which build was
 * loaded: backend is "js" or "wasm".
 */

const times = { scriptStart: performance.now() };

/*
 * Persistent file changes, applied one after the other. "exited" waits for this queue, since the
 * page terminates the worker as soon as it receives that message.
 */
let fsQueue = Promise.resolve();

/*
 * The page adds ?v=<time> to the URL of this script, and the same value is passed on to the modules,
 * so that the browser never runs a cached copy of an older build (a development convenience).
 */
const v = new URL(import.meta.url).searchParams.get("v") || Date.now();
await import("./fastTimeout.js?v=" + v);
times.fastTimeout = performance.now();
const m = await loadInterpreter();
times.module = performance.now();

/*
 * Loads the compiled interpreter and returns its exported functions. The JavaScript build is
 * classes.js, an ES module. The WebAssembly GC build (-Pwasm) is classes.wasm, loaded by TeaVM's
 * runtime, classes.wasm-runtime.js, whose exports object has the same functions. The worker uses
 * whichever build is next to it, so the page, the tests and the benchmark work with both.
 */
async function loadInterpreter() {
    try {
        const js = await import("./classes.js?v=" + v);
        times.backend = "js";
        return js;
    } catch (e) {
        const probe = await fetch("./classes.wasm-runtime.js?v=" + v).catch(() => null);
        if (!probe || !probe.ok) throw e;           // neither build: report the original error
        const runtime = await probe.text();
        let load;
        if (/^\s*export\b/m.test(runtime)) {
            // Modular runtime: an ES module with a named load export
            load = (await import("./classes.wasm-runtime.js?v=" + v)).load;
        } else {
            // Classic runtime: a script that defines TeaVM.wasmGC on the global object. A module
            // worker cannot use importScripts, so it runs in global scope through indirect eval.
            (0, eval)(runtime);
            load = globalThis.TeaVM.wasmGC.load;
        }
        const teavm = await load("./classes.wasm?v=" + v);
        times.backend = "wasm";
        return teavm.exports;
    }
}

/*
 * Page output. System.out and System.err reach jolieOut through PageOutputStream. Jolie's logger
 * reaches console.*, since TeaVM's java.util.logging writes to the console, and so do JavaScript
 * errors: every console call is forwarded to the page too, with its level as a tag. In a process,
 * both go to standard error of the program that started it instead (see "Processes" below), while
 * System.out and System.err go there directly (jolie.compat.proc.ParentProcess, self.jolieStream).
 */

// In a process: the channel to the program that started it
let parentPort = null;

self.jolieOut = text => {
    if (parentPort) toParent(2, text);
    else postMessage({ type: "out", text });
};
self.jolieExited = name => {
    fsQueue.then(() => {
        // A process reports its exit code to its parent first: the page terminates it on "exited"
        if (parentPort) parentPort.postMessage({ type: "exit", code: self.jolieExitCode ?? 0 });
        postMessage({ type: "exited", name });
    });
};
for (const level of ["error", "warn", "info", "log", "debug"]) {
    const original = console[level].bind(console);
    console[level] = (...args) => {
        // In a process, the log goes to standard error, as java.util.logging's console handler does
        if (parentPort) toParent(2, args.join(" ") + "\n");
        else postMessage({ type: "out", text: "[" + level + "] " + args.join(" ") + "\n" });
        original(...args);
    };
}

/* Bytes to a binary string, one character per byte: the form Java receives data in. */
function toBinary(bytes) {
    let s = "";
    for (let i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
    return s;
}

/*
 * Processes (see processes.js and jolie.compat.proc). A program that starts the jolie command gets a
 * process: another worker, created by the page, joined to this one by a MessageChannel that carries
 * the process's standard streams and exit code. In that worker, parentPort is this channel, and the
 * program's output goes there instead of to the page.
 */

const procs = new Map();              // in a parent: process id -> its end of the channel
const utf8 = new TextEncoder();

/* Sends output of this process to its parent: fd 1 is standard output, 2 standard error. */
function toParent(fd, text) {
    parentPort.postMessage({ type: "data", fd, data: toBinary(utf8.encode(text)) });
}
self.jolieStream = (fd, data) => parentPort?.postMessage({ type: "data", fd, data });

self.jolieSpawn = (id, args, dir) => {
    const ch = new MessageChannel();
    procs.set(id, ch.port1);
    ch.port1.onmessage = e => {
        const d = e.data;
        if (!procs.has(id)) return;     // already ended (destroyed)
        if (d.type === "data") {
            m.procData(id, d.fd, d.data);
        } else if (d.type === "exit") {
            procs.delete(id);
            ch.port1.close();
            m.procExit(id, d.code);
        }
    };
    postMessage({ type: "spawn", id, args, dir, port: ch.port2, stackTraces: !!self.jolieStackTraces }, [ch.port2]);
};
self.jolieProcStdin = (id, data) => procs.get(id)?.postMessage({ type: "stdin", data });
self.jolieProcStdinClose = id => procs.get(id)?.postMessage({ type: "stdinEof" });
self.jolieProcKill = id => postMessage({ type: "kill", id });

/* The end of a process that did not report it itself: destroyed, or its worker failed. */
function procEnded(id, code, error) {
    const port = procs.get(id);
    if (!port) return;
    procs.delete(id);
    port.close();
    if (error) m.procData(id, 2, toBinary(utf8.encode(error + "\n")));
    m.procExit(id, code);
}

/* In a process: standard input from the parent, as bytes; decoded as a stream, since a character
 * may be split between two writes. */
function attachParent(port) {
    parentPort = port;
    const decoder = new TextDecoder();
    port.onmessage = e => {
        const d = e.data;
        if (d.type === "stdin") {
            m.stdin(decoder.decode(Uint8Array.from(d.data, c => c.charCodeAt(0)), { stream: true }));
        } else if (d.type === "stdinEof") {
            const rest = decoder.decode();
            if (rest) m.stdin(rest);
            m.stdinClose();
        }
    };
}

/*
 * Persistent files (OPFS), in the folder "jolie", shared by all the programs of the page. Before a
 * program starts, the whole folder is loaded into its in-memory file system; afterwards, every change
 * the program makes is copied back in the background (jolie.compat.fs.HttpFileSystem calls
 * self.jolieFs).
 */

const storage = (async () => {
    const root = await navigator.storage.getDirectory();
    return root.getDirectoryHandle("jolie", { create: true });
})();

function fsTask(task) {
    fsQueue = fsQueue.then(task).catch(e => console.warn("[files] " + e));
}

/* The directory that contains a path, and the last part of the path. */
async function parentDir(path, create) {
    const parts = path.split("/").filter(Boolean);
    let dir = await storage;
    for (const part of parts.slice(0, -1)) dir = await dir.getDirectoryHandle(part, { create });
    return [dir, parts[parts.length - 1]];
}

self.jolieFs = {
    write: (path, data) => fsTask(async () => {
        const [dir, name] = await parentDir(path, true);
        const handle = await dir.getFileHandle(name, { create: true });
        const writable = await handle.createWritable();
        await writable.write(Uint8Array.from(data, c => c.charCodeAt(0)));
        await writable.close();
    }),
    mkdir: path => fsTask(async () => {
        let dir = await storage;
        for (const part of path.split("/").filter(Boolean)) dir = await dir.getDirectoryHandle(part, { create: true });
    }),
    remove: path => fsTask(async () => {
        const [dir, name] = await parentDir(path, false);
        await dir.removeEntry(name, { recursive: true });
    }),
};

/* Copies the persistent folder into the program's file system. */
async function preloadFiles() {
    async function walk(dir, prefix) {
        for await (const [name, handle] of dir.entries()) {
            const path = prefix + "/" + name;
            if (handle.kind === "directory") {
                m.fsPreloadDirectory(path);
                await walk(handle, path);
            } else {
                const bytes = new Uint8Array(await (await handle.getFile()).arrayBuffer());
                m.fsPreloadFile(path, toBinary(bytes));
            }
        }
    }
    try {
        await walk(await storage, "");
    } catch (e) {
        console.warn("[files] could not load persistent files: " + e);
    }
}

/*
 * The virtual network. Java sees each connection as a numeric handle (jolie.compat.net.VirtualNetwork),
 * and the host of the socket:// location decides where the connection goes:
 *   "localhost", or this page's node name  -> another program of this page, joined by the page with a
 *                                             MessageChannel;
 *   any other host, with a relay           -> the relay: a program on another machine, or a TCP host;
 *   any other host, without a relay        -> this page.
 * A listening port is registered on the page and, with a relay, also at the relay, under this page's
 * node name.
 */

let nodeName = "localhost";
const channels = new Map();    // handle -> { send( binary string ), close() }
const localByCid = new Map();  // connection id given by the page -> handle
let nextHandle = 1;

function newHandle(channel) {
    const h = nextHandle++;
    channels.set(h, channel);
    return h;
}

function closedByPeer(h) {
    if (channels.delete(h)) m.netClosed(h);
}

/* A connection to another program of this page, over the MessagePort the page created. */
function attachLocal(mport, cid) {
    const h = newHandle({
        send: s => mport.postMessage(s),
        close: () => mport.postMessage(null),
    });
    localByCid.set(cid, h);
    mport.onmessage = e => {
        if (e.data === null) closedByPeer(h);
        else m.netData(h, e.data);
    };
    return h;
}

/*
 * The relay: one WebSocket per worker. Control messages are JSON; data travels in binary frames of a
 * 4-byte connection id followed by the bytes.
 */

let relay = null;   // { ws, open: Promise<boolean>, byCid: Map cid -> handle, pending: Map id -> resolve }

function startRelay(url) {
    const ws = new WebSocket(url);
    ws.binaryType = "arraybuffer";
    const r = { ws, byCid: new Map(), pending: new Map() };
    r.open = new Promise(resolve => {
        ws.onopen = () => {
            ws.send(JSON.stringify({ t: "hello", node: nodeName }));
            resolve(true);
        };
        ws.onerror = () => {
            console.warn("[net] cannot reach relay " + url + ": only this page is reachable");
            resolve(false);
        };
    });
    ws.onmessage = e => {
        if (typeof e.data !== "string") {
            const cid = new DataView(e.data).getUint32(0);
            const h = r.byCid.get(cid);
            if (h !== undefined) m.netData(h, toBinary(new Uint8Array(e.data, 4)));
            return;
        }
        const msg = JSON.parse(e.data);
        switch (msg.t) {
            case "listenResult":
            case "connectResult": {
                const resolve = r.pending.get(msg.id);
                r.pending.delete(msg.id);
                resolve?.(msg);
                break;
            }
            case "incoming":
                m.netIncoming(msg.port, attachRelay(msg.cid));
                break;
            case "close": {
                const h = r.byCid.get(msg.cid);
                r.byCid.delete(msg.cid);
                if (h !== undefined) closedByPeer(h);
                break;
            }
        }
    };
    // Losing the relay closes its connections and fails the requests still waiting for an answer
    ws.onclose = () => {
        for (const h of r.byCid.values()) closedByPeer(h);
        r.byCid.clear();
        for (const resolve of r.pending.values()) resolve({ ok: 0, cid: 0, error: "relay connection lost" });
        r.pending.clear();
        if (relay === r) relay = null;
    };
    relay = r;
}

/* Sends a request to the relay and waits for its answer. */
async function relayRequest(msg) {
    const r = relay;
    if (!r || !(await r.open) || r.ws.readyState !== WebSocket.OPEN) return { ok: 0, cid: 0, error: "no relay" };
    return new Promise(resolve => {
        r.pending.set(msg.id, resolve);
        r.ws.send(JSON.stringify(msg));
    });
}

/* A connection through the relay, identified there by cid. */
function attachRelay(cid) {
    const r = relay;
    const h = newHandle({
        send: s => {
            if (r.ws.readyState !== WebSocket.OPEN) return;
            const frame = new Uint8Array(4 + s.length);
            new DataView(frame.buffer).setUint32(0, cid);
            for (let i = 0; i < s.length; i++) frame[4 + i] = s.charCodeAt(i);
            r.ws.send(frame);
        },
        close: () => {
            r.byCid.delete(cid);
            if (r.ws.readyState === WebSocket.OPEN) r.ws.send(JSON.stringify({ t: "close", cid }));
        },
    });
    r.byCid.set(cid, h);
    return h;
}

const isLocal = host => !host || host === "localhost" || host === nodeName;

/* The calls from Java (jolie.compat.net.NetJs); results go back through the net* exports. */

const listening = new Map();   // listen request id -> port, until the page answers

self.jolieNet = {
    listen: (port, id) => {
        listening.set(id, port);
        postMessage({ type: "listen", port, id });
    },
    unlisten: port => {
        postMessage({ type: "unlisten", port });
        if (relay && relay.ws.readyState === WebSocket.OPEN) relay.ws.send(JSON.stringify({ t: "unlisten", port }));
    },
    connect: (host, port, id) => {
        if (isLocal(host) || !relay) {
            postMessage({ type: "connect", port, id });
            return;
        }
        relayRequest({ t: "connect", host, port, id }).then(res => {
            if (!res.cid) console.warn("[net] connection to " + host + ":" + port + " refused: " + (res.error || "unknown"));
            m.netConnectResult(id, res.cid ? attachRelay(res.cid) : 0);
        });
    },
    send: (h, s) => channels.get(h)?.send(s),
    close: h => {
        const channel = channels.get(h);
        if (channel) {
            channels.delete(h);
            channel.close();
        }
    },
};

/*
 * The page has answered a listen request. With a relay, the port must also be free at the relay
 * under this node's name; if the relay is unreachable, the port still works on this page.
 */
async function onListenResult(id, ok) {
    const port = listening.get(id);
    listening.delete(id);
    if (ok && relay) {
        const res = await relayRequest({ t: "listen", port, id });
        if (!res.ok) {
            if (res.error) {
                console.warn("[net] relay: " + res.error + " (port " + port + " is only reachable on this page)");
            } else {
                console.warn("[net] port " + port + " is already in use on node " + nodeName);
                postMessage({ type: "unlisten", port });
                m.netListenResult(id, 0);
                return;
            }
        }
    }
    m.netListenResult(id, ok);
}

m.netEnable();
times.netEnabled = performance.now();

/*
 * The stack-trace option of a program (see jolie.compat.DebugOptions). Besides asking the interpreter
 * for stack traces, it makes JavaScript errors carry theirs: TeaVM turns an error of the compiled code
 * (e.g. a TypeError on null) into a RuntimeException whose message is the error's toString(), with no
 * Java stack trace, so the JavaScript stack, with the names of the compiled Java methods, is the only
 * way to tell where it happened.
 */
function enableStackTraces() {
    self.jolieStackTraces = true;
    Error.stackTraceLimit = 40;
    Error.prototype.toString = function () {
        return this.stack || (this.name + ": " + this.message);
    };
}

/* Messages from the page. */

onmessage = async e => {
    const msg = e.data;
    switch (msg.type) {
        case "start": {
            if (msg.stackTraces) enableStackTraces();
            if (msg.diagnostics) self.jolieDiagnostics = true;
            if (msg.keepEmbedded) self.jolieKeepEmbedded = true;
            if (msg.node) nodeName = msg.node;
            if (msg.relay) startRelay(msg.relay);
            const preloadStart = performance.now();
            await preloadFiles();
            const preloaded = performance.now();
            if (msg.dir) m.chdir(msg.dir);
            m.start(msg.name, msg.source);
            postMessage({ type: "started", times: { preloadStart, preloaded, started: performance.now() } });
            break;
        }
        case "exec": {
            attachParent(msg.port);
            if (msg.stackTraces) enableStackTraces();
            try {
                if (msg.node) nodeName = msg.node;
                if (msg.relay) startRelay(msg.relay);
                await preloadFiles();
                m.exec(msg.name, msg.args, msg.dir);
                postMessage({ type: "started" });
            } catch (e) {
                // The program could not start: the parent gets the error and an exit code, not silence
                toParent(2, "[" + msg.name + "] " + e + "\n");
                parentPort.postMessage({ type: "exit", code: 1 });
                postMessage({ type: "exited", name: msg.name });
            }
            break;
        }
        case "procEnded":
            procEnded(msg.id, msg.code, msg.error);
            break;
        case "stop":
            m.stopAll();
            break;

        case "stdin":
            m.stdin(msg.text);
            break;
        case "stdinEof":
            m.stdinClose();
            break;

        case "parse":
            postMessage({ type: "reply", id: msg.id, text: m.parse(msg.source) });
            break;
        case "probe":
            postMessage({ type: "reply", id: msg.id, text: m.probe() });
            break;
        case "probeThreads":
            m.probeThreads();
            break;

        case "listenResult":
            onListenResult(msg.id, msg.ok);
            break;
        case "connectResult":
            m.netConnectResult(msg.id, msg.mport ? attachLocal(msg.mport, msg.cid) : 0);
            break;
        case "incoming":
            m.netIncoming(msg.port, attachLocal(msg.mport, msg.cid));
            break;
        case "peerGone": {
            const h = localByCid.get(msg.cid);
            localByCid.delete(msg.cid);
            if (h !== undefined) closedByPeer(h);
            break;
        }
    }
};

times.ready = performance.now();
postMessage({ type: "ready", times });
