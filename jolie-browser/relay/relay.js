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
 * The relay of the Jolie browser build: it connects Jolie programs running in browsers on different
 * machines, and bridges them to real TCP hosts (e.g. Jolie on the JVM).
 *
 *   node relay.js [options]
 *     --config <file>                JSON configuration (default: relay.config.json, if present)
 *     --port <n>                     port of the page and of the WebSocket (default 8090)
 *     --web <folder>                 also serve the page from this folder, at http://<this machine>:<port>/
 *     --allow <host:port>            a TCP host browser programs may connect to (repeatable; "host:*"
 *                                    allows any port)
 *     --expose <tcpPort>=<node>:<port>   a TCP port of this machine that leads to a port a browser
 *                                    program listens on (repeatable)
 *
 * The configuration file has the same settings: { "port", "web", "allowTcp": [...], "expose":
 * [{ "tcpPort", "node", "port" }] }. Rules from the file and from the command line are combined.
 *
 * Protocol. Every worker of a page (worker.js) opens one WebSocket to the relay and introduces itself
 * with its page's node name. Text frames carry JSON control messages; binary frames carry the data of
 * a connection: [4-byte connection id, big-endian][bytes].
 *
 *   worker -> relay:  { t: "hello", node }
 *                     { t: "listen", port, id }         -> { t: "listenResult", id, ok }
 *                     { t: "unlisten", port }
 *                     { t: "connect", host, port, id }  -> { t: "connectResult", id, cid }  (cid 0: refused)
 *                     { t: "close", cid }
 *   relay -> worker:  { t: "incoming", port, cid }
 *                     { t: "close", cid }                (the other side closed, or disappeared)
 *
 * A connection to host:port goes to the browser program listening on that port of node "host" if
 * there is one, otherwise to the real TCP host, if the allowTcp rules allow it. Nothing else is
 * reachable. The expose rules work the other way: a TCP client (e.g. a JVM program) connecting to the
 * exposed port reaches the browser program.
 *
 * Pages can also watch the network ({ t: "watch" }): on every change they get
 * { t: "nodes", nodes: [{ node, ports }] }.
 *
 * Data is forwarded as it comes, without flow control: a fast sender and a slow receiver make the
 * relay buffer the difference in memory.
 */

"use strict";

const fs = require("node:fs");
const http = require("node:http");
const net = require("node:net");
const path = require("node:path");
const { WebSocketServer } = require("ws");

/*
 * Configuration: command line, then configuration file, then defaults.
 */

function parseArgs(argv) {
    const opts = { allowTcp: [], expose: [] };
    for (let i = 0; i < argv.length; i++) {
        const a = argv[i], next = () => argv[++i];
        if (a === "--config") opts.config = next();
        else if (a === "--port") opts.port = Number(next());
        else if (a === "--web") opts.web = next();
        else if (a === "--allow") opts.allowTcp.push(next());
        else if (a === "--expose") {
            const m = /^(\d+)=(.+):(\d+)$/.exec(next() || "");
            if (!m) {
                console.error("--expose expects <tcpPort>=<node>:<port>");
                process.exit(1);
            }
            opts.expose.push({ tcpPort: Number(m[1]), node: m[2], port: Number(m[3]) });
        } else if (!a.startsWith("--")) {
            // The older form: node relay.js relay.config.json
            opts.config = a;
        } else {
            console.error("unknown option " + a);
            process.exit(1);
        }
    }
    return opts;
}

const args = parseArgs(process.argv.slice(2));
const configFile = args.config || "relay.config.json";
const fileConfig = fs.existsSync(configFile) ? JSON.parse(fs.readFileSync(configFile, "utf8")) : {};
const config = {
    port: args.port || fileConfig.port || 8090,
    web: args.web || fileConfig.web || null,
    // From the file and the command line together; a rule given in both counts once
    allowTcp: [...new Set([...(fileConfig.allowTcp || []), ...args.allowTcp])],
    expose: [...new Map([...(fileConfig.expose || []), ...args.expose].map(e => [e.tcpPort, e])).values()],
};
if (fs.existsSync(configFile)) console.log("(also using " + path.resolve(configFile) + ")");

/* Whether a TCP host may be reached: "host:port" or "host:*" rules; nothing is allowed by default. */
function tcpAllowed(host, port) {
    return config.allowTcp.some(rule => {
        const i = rule.lastIndexOf(":");
        const h = rule.substring(0, i), p = rule.substring(i + 1);
        return h === host && (p === "*" || Number(p) === port);
    });
}

const log = (...items) => console.log(new Date().toISOString().substring(11, 19), ...items);

/*
 * State. A connection has two ends, each a WebSocket (a browser worker) or a TCP socket; every
 * WebSocket also records the connections it takes part in (ws.cids) and the ports it listens on.
 */

const listeners = new Map();   // "node:port" -> WebSocket
const conns = new Map();       // cid -> { a: end, b: end }, end = { ws } | { tcp }
let nextCid = 1;
const watchers = new Set();    // pages showing the network

/* Sends every watching page the nodes online and the ports they listen on. */
function broadcastNodes() {
    const byNode = new Map();
    for (const client of wss.clients) {
        if (client.node && !client.watcher) byNode.set(client.node, new Set());
    }
    for (const key of listeners.keys()) {
        const i = key.lastIndexOf(":");
        const node = key.substring(0, i);
        if (!byNode.has(node)) byNode.set(node, new Set());
        byNode.get(node).add(Number(key.substring(i + 1)));
    }
    const nodes = [...byNode].map(([node, ports]) => ({ node, ports: [...ports].sort((a, b) => a - b) }))
        .sort((a, b) => a.node.localeCompare(b.node));
    for (const w of watchers) sendJson(w, { t: "nodes", nodes });
}

function frame(cid, payload) {
    const head = Buffer.alloc(4);
    head.writeUInt32BE(cid, 0);
    return Buffer.concat([head, payload]);
}

function sendJson(ws, msg) {
    if (ws.readyState === ws.OPEN) ws.send(JSON.stringify(msg));
}

/* The other end of a connection, seen from `self` (a WebSocket or a TCP socket). */
function otherEnd(conn, self) {
    return (conn.a.ws === self || conn.a.tcp === self) ? conn.b : conn.a;
}

/* Delivers bytes to one end of a connection. */
function deliver(end, cid, payload) {
    if (end.ws) {
        if (end.ws.readyState === end.ws.OPEN) end.ws.send(frame(cid, payload));
    } else {
        end.tcp.write(payload);
    }
}

/* Closes a connection; `from` is the side that closed it, which is not notified. */
function closeConn(cid, from) {
    const conn = conns.get(cid);
    if (!conn) return;
    conns.delete(cid);
    for (const end of [conn.a, conn.b]) {
        if (end.ws) {
            end.ws.cids.delete(cid);
            if (end.ws !== from) sendJson(end.ws, { t: "close", cid });
        } else if (end.tcp !== from) {
            end.tcp.end();
        }
    }
}

/* Makes a TCP socket one end of connection cid; the other end is `peer`, a WebSocket end. */
function wireTcp(cid, sock, peer) {
    sock.on("data", chunk => deliver(peer, cid, chunk));
    sock.on("close", () => closeConn(cid, sock));
    sock.on("error", e => log("tcp", cid, e.message));
}

/*
 * The web server: the page's files (--web), and the WebSocket endpoint on the same port.
 */

const TYPES = {
    ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".mjs": "text/javascript; charset=utf-8",
    ".json": "application/json", ".map": "application/json", ".css": "text/css",
    ".ol": "text/plain; charset=utf-8", ".iol": "text/plain; charset=utf-8", ".txt": "text/plain; charset=utf-8",
    ".svg": "image/svg+xml", ".png": "image/png", ".ico": "image/x-icon",
};

/*
 * Serves the page's files. A folder requested without "/" is redirected to "/", as static servers do,
 * and a folder without index.html is listed: the browser's file system (HttpFileSystem) relies on
 * both to recognise directories.
 */
function serveStatic(req, res) {
    const url = new URL(req.url, "http://x");
    if (url.pathname === "/.jolie-relay") {
        // Lets the page find out that the relay serves it, so it can connect to it by default
        res.writeHead(200, { "content-type": "application/json", "cache-control": "no-store" });
        res.end(JSON.stringify({ relay: true }));
        return;
    }
    if (!config.web) {
        res.writeHead(404);
        res.end("this relay does not serve a page (start it with --web <folder>)");
        return;
    }
    let requested;
    try {
        requested = decodeURIComponent(url.pathname);
    } catch (e) {
        // A malformed escape such as "%E0%A4%A"
        res.writeHead(400);
        res.end();
        return;
    }
    const root = path.resolve(config.web);
    const file = path.resolve(root, "." + requested);
    if (file !== root && !file.startsWith(root + path.sep)) {
        res.writeHead(403);
        res.end();
        return;
    }
    fs.stat(file, (err, st) => {
        if (err) {
            res.writeHead(404);
            res.end();
            return;
        }
        if (st.isDirectory()) {
            if (!url.pathname.endsWith("/")) {
                res.writeHead(301, { location: url.pathname + "/" + url.search });
                res.end();
                return;
            }
            const index = path.join(file, "index.html");
            if (fs.existsSync(index)) return send(index);
            res.writeHead(200, { "content-type": "text/plain; charset=utf-8" });
            res.end(fs.readdirSync(file).join("\n"));
            return;
        }
        send(file);
    });
    function send(f) {
        res.writeHead(200, {
            "content-type": TYPES[path.extname(f).toLowerCase()] || "application/octet-stream",
            "cache-control": "no-cache",
        });
        fs.createReadStream(f).pipe(res);
    }
}

const server = http.createServer(serveStatic);
server.on("error", e => {
    console.error("cannot open port " + config.port + ": " + e.message + " (another relay running? try --port)");
    process.exit(1);
});
const wss = new WebSocketServer({ server });
server.listen(config.port, () => {
    log("relay on port " + config.port
        + (config.web ? " | page: http://<this machine>:" + config.port + "/ from " + path.resolve(config.web) : ""));
    log("allowTcp: " + JSON.stringify(config.allowTcp));
});

/*
 * The browser workers (and the watching pages).
 */

wss.on("connection", (ws, req) => {
    ws.node = null;
    ws.ports = new Set();
    ws.cids = new Set();
    const who = () => `${ws.node || "?"} (${req.socket.remoteAddress})`;

    /*
     * An invalid frame, or a connection reset, is reported here; without a listener, the ws library
     * would throw, and one bad client would stop the relay. The "close" event follows and cleans up.
     */
    ws.on("error", e => log("websocket error", who(), e.message));

    ws.on("message", (data, isBinary) => {
        if (isBinary) {
            if (data.length < 4) return;
            const cid = data.readUInt32BE(0);
            // Only the two ends of a connection may send on it
            if (!ws.cids.has(cid)) return;
            const conn = conns.get(cid);
            if (conn) deliver(otherEnd(conn, ws), cid, data.subarray(4));
            return;
        }
        let msg;
        try {
            msg = JSON.parse(data.toString());
        } catch {
            return;
        }
        switch (msg.t) {
            case "hello":
                ws.node = String(msg.node);
                log("hello", who());
                broadcastNodes();
                break;

            case "watch":
                ws.watcher = true;
                watchers.add(ws);
                broadcastNodes();
                break;

            case "listen": {
                // A port belongs to a node, so a worker must say which node it is first
                const key = ws.node + ":" + msg.port;
                const owner = listeners.get(key);
                const ok = ws.node !== null && (!owner || owner === ws);
                if (ok) {
                    listeners.set(key, ws);
                    ws.ports.add(msg.port);
                }
                sendJson(ws, { t: "listenResult", id: msg.id, ok: ok ? 1 : 0 });
                log(ok ? "listen" : "listen refused", key);
                if (ok) broadcastNodes();
                break;
            }

            case "unlisten": {
                const key = ws.node + ":" + msg.port;
                if (listeners.get(key) === ws) {
                    listeners.delete(key);
                    ws.ports.delete(msg.port);
                    broadcastNodes();
                }
                break;
            }

            case "connect": {
                const host = String(msg.host), port = Number(msg.port);
                const target = listeners.get(host + ":" + port);
                if (target) {
                    const cid = nextCid++;
                    conns.set(cid, { a: { ws }, b: { ws: target } });
                    ws.cids.add(cid);
                    target.cids.add(cid);
                    sendJson(target, { t: "incoming", port, cid });
                    sendJson(ws, { t: "connectResult", id: msg.id, cid });
                    log("connect", who(), "->", host + ":" + port, "cid", cid);
                } else if (tcpAllowed(host, port)) {
                    const sock = net.connect(port, host);
                    const cid = nextCid++;
                    sock.once("connect", () => {
                        conns.set(cid, { a: { ws }, b: { tcp: sock } });
                        ws.cids.add(cid);
                        wireTcp(cid, sock, { ws });
                        sendJson(ws, { t: "connectResult", id: msg.id, cid });
                        log("tcp connect", who(), "->", host + ":" + port, "cid", cid);
                    });
                    // Before the connection is made, an error means it was refused
                    sock.once("error", e => {
                        if (!conns.has(cid)) {
                            sendJson(ws, { t: "connectResult", id: msg.id, cid: 0, error: e.message });
                            log("tcp connect failed", host + ":" + port, e.message);
                        }
                    });
                } else {
                    sendJson(ws, { t: "connectResult", id: msg.id, cid: 0, error: "no such node/port, and TCP not allowed" });
                    log("connect refused", who(), "->", host + ":" + port);
                }
                break;
            }

            case "close":
                // Only the two ends of a connection may close it
                if (ws.cids.has(msg.cid)) closeConn(msg.cid, ws);
                break;
        }
    });

    // A worker that goes away releases its ports and closes its connections
    ws.on("close", () => {
        for (const port of ws.ports) {
            const key = ws.node + ":" + port;
            if (listeners.get(key) === ws) listeners.delete(key);
        }
        for (const cid of [...ws.cids]) closeConn(cid, ws);
        watchers.delete(ws);
        if (!ws.watcher) {
            log("bye", who());
            broadcastNodes();
        }
    });
});

/*
 * Exposed TCP ports (TCP client -> browser program).
 */

for (const rule of config.expose) {
    net.createServer(sock => {
        const target = listeners.get(rule.node + ":" + rule.port);
        if (!target) {
            sock.destroy();
            log("expose: nobody listens on", rule.node + ":" + rule.port);
            return;
        }
        const cid = nextCid++;
        const peer = { ws: target };
        conns.set(cid, { a: { tcp: sock }, b: peer });
        target.cids.add(cid);
        wireTcp(cid, sock, peer);
        sendJson(target, { t: "incoming", port: rule.port, cid });
        log("tcp in", sock.remoteAddress, "->", rule.node + ":" + rule.port, "cid", cid);
    }).on("error", e => log("cannot expose tcp " + rule.tcpPort + ": " + e.message + " (is something else using that port?)"))
        .listen(rule.tcpPort, () => log("exposing tcp", rule.tcpPort, "->", rule.node + ":" + rule.port));
}
