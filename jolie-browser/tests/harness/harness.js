// The browser side of run-browser.js. It runs the programs of one test the way index.html does: one
// Web Worker per program (worker.js of the build), the same virtual network router between them,
// and the same persistent folder (OPFS "jolie"), emptied before every test.
//
// run-browser.js calls window.runTest(test) through Playwright and gets back what each program
// printed.

// Processes (the jolie command run by a program): the same module as index.html, from the build
import { createProcesses } from "/processes.js";

const SETTLE_MS = 300;

// ---------------------------------------------------------------- virtual network router
// The same pairing as in index.html: workers ask to listen on and connect to ports, the page joins
// them with a MessageChannel.

const listeners = new Map();   // port -> worker
const conns = new Map();       // connection id -> { a: worker, b: worker }
let nextCid = 1;

function route(w, d) {
    switch (d.type) {
        case "listen": {
            const owner = listeners.get(d.port);
            const ok = !owner || owner === w;
            if (ok) listeners.set(d.port, w);
            w.postMessage({ type: "listenResult", id: d.id, ok: ok ? 1 : 0 });
            return true;
        }
        case "unlisten":
            if (listeners.get(d.port) === w) listeners.delete(d.port);
            return true;
        case "connect": {
            const target = listeners.get(d.port);
            if (!target) {
                w.postMessage({ type: "connectResult", id: d.id });
                return true;
            }
            const cid = nextCid++;
            conns.set(cid, { a: w, b: target });
            const ch = new MessageChannel();
            target.postMessage({ type: "incoming", port: d.port, cid, mport: ch.port1 }, [ch.port1]);
            w.postMessage({ type: "connectResult", id: d.id, cid, mport: ch.port2 }, [ch.port2]);
            return true;
        }
    }
    return false;
}

function forget(w) {
    for (const [port, owner] of listeners) if (owner === w) listeners.delete(port);
    for (const [cid, c] of conns) {
        if (c.a !== w && c.b !== w) continue;
        conns.delete(cid);
        const other = c.a === w ? c.b : c.a;
        if (other !== w) other.postMessage({ type: "peerGone", cid });
    }
}

// ---------------------------------------------------------------- processes
// Programs started by other programs; their output goes to the program that started them.

// Their steps are added to the parent's output as "[debug] " lines: logged, so not compared, but
// shown in the raw output of a failed test.
const runsByWorker = new Map();     // worker -> run
const processes = createProcesses({
    route, forget,
    network: () => ({}),
    workerUrl: () => "/worker.js?v=" + Date.now(),
    log: (w, text) => {
        const run = runsByWorker.get(w);
        if (run) run.output += "[debug] [process] " + text + "\n";
    },
});

// ---------------------------------------------------------------- persistent folder

async function resetStorage(files) {
    const root = await navigator.storage.getDirectory();
    await root.removeEntry("jolie", { recursive: true }).catch(() => {});
    const dir = await root.getDirectoryHandle("jolie", { create: true });
    for (const f of files) {
        const handle = await dir.getFileHandle(f.name, { create: true });
        const writable = await handle.createWritable();
        await writable.write(Uint8Array.from(atob(f.base64), c => c.charCodeAt(0)));
        await writable.close();
    }
}

// ---------------------------------------------------------------- programs

const sleep = ms => new Promise(r => setTimeout(r, ms));

/** Waits for a promise, failing with the message if it takes longer than ms. */
function withTimeout(promise, ms, message) {
    let timer;
    const limit = new Promise((_, reject) => { timer = setTimeout(() => reject(new Error(`${message} after ${ms} ms`)), ms); });
    return Promise.race([promise, limit]).finally(() => clearTimeout(timer));
}

/** Starts one program in a new worker. */
function startProgram(program) {
    const run = {
        name: program.name, output: "", worker: null, ports: new Set(),
        /*
         * Milliseconds since the worker was created, as seen by the page: interpreter loaded (ready),
         * first output, end of the program. worker and started are the marks worker.js measures
         * itself, on its own clock (see worker.js), when it sends them.
         */
        times: { ready: null, firstOutput: null, exited: null, worker: null, started: null },
    };
    const created = performance.now();
    const elapsed = () => performance.now() - created;
    let onExit, onListen;
    run.exited = new Promise(r => { onExit = r; });
    run.listening = port => new Promise(r => {
        if (run.ports.has(port)) r();
        else onListen = p => { if (p === port) r(); };
    });

    const w = new Worker("/worker.js?v=" + Date.now(), { type: "module" });
    run.worker = w;
    runsByWorker.set(w, run);
    w.onmessage = e => {
        const d = e.data;
        if (d.type === "listen") { run.ports.add(d.port); onListen?.(d.port); }
        if (route(w, d)) return;
        if (processes.handle(w, d)) return;
        switch (d.type) {
            case "ready":
                run.times.ready = elapsed();
                run.times.worker = d.times || null;
                // node and relay: only for tests through the relay (see bench.js)
                w.postMessage({ type: "start", name: program.name, source: program.source, node: program.node, relay: program.relay, dir: program.dir, stackTraces: program.stackTraces, diagnostics: program.diagnostics, keepEmbedded: program.keepEmbedded });
                break;
            case "started":
                run.times.started = d.times || null;
                if (program.stdin) w.postMessage({ type: "stdin", text: program.stdin });
                w.postMessage({ type: "stdinEof" });
                break;
            case "out": {
                /*
                 * worker.js forwards console.* calls (Jolie's logger) as one message starting with
                 * "[level] ", but a log message can span several lines (e.g. an unhandled fault with
                 * its source location). Every line of such a message gets the tag, so that the runner
                 * can tell log lines from standard output line by line.
                 */
                let text = d.text;
                if (run.times.firstOutput === null) run.times.firstOutput = elapsed();
                const tag = /^\[(error|warn|info|log|debug)\] /.exec(text);
                if (tag) text = text.replace(/\n(?!$)/g, "\n" + tag[0]);
                run.output += text;
                // JolieJS reports a failure to start or run this way, without an "exited" message
                if (run.output.includes(`[${program.name}] ERROR at `)) onExit("error");
                break;
            }
            case "exited":
                if (d.name === undefined || d.name === program.name) {
                    run.times.exited = elapsed();
                    onExit("exited");
                }
                break;
        }
    };
    w.onerror = e => {
        run.output += `[worker error] ${e.message}\n`;
        onExit("worker error");
    };
    return run;
}

function stopProgram(run) {
    processes.killAll(run.worker);
    forget(run.worker);
    run.worker.terminate();
}

/**
 * Runs the programs of a test in order. A background program is started and the next one follows
 * as soon as it listens on its port (or after its delay); any other program must end first.
 *
 * @returns {Promise<{ outputs: Object<string, string>, times: Object<string, object>, problem: string | null }>}
 */
window.runTest = async test => {
    await resetStorage(test.files);
    const runs = [];
    let problem = null;

    try {
        for (const program of test.programs) {
            const run = startProgram(program);
            runs.push(run);
            if (program.background) {
                if (program.port) {
                    await withTimeout(run.listening(program.port), test.timeout, `${program.name} not listening on ${program.port}`);
                    // e.g. for the port to be registered at the relay, which the page does not see
                    if (program.delay) await sleep(program.delay);
                } else {
                    await sleep(program.delay || 1000);
                }
            } else {
                await withTimeout(run.exited, test.timeout, `${program.name} did not end`);
            }
        }
        await sleep(SETTLE_MS);
    } catch (e) {
        problem = e.message;
    } finally {
        runs.forEach(stopProgram);
    }
    return {
        outputs: Object.fromEntries(runs.map(r => [r.name, r.output])),
        times: Object.fromEntries(runs.map(r => [r.name, r.times])),
        problem,
    };
};

window.harnessReady = true;
