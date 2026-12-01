// Checks the relay end to end: npm test (in this folder).
//
// Starts relay.js on free ports, with WebSocket clients standing in for browser workers and a small
// TCP echo server standing in for a JVM program, and checks: connections between nodes, data in both
// directions, that only the two ends of a connection can use it, the TCP bridge (--allow), an exposed
// TCP port (--expose), cleanup when a worker goes away, and that malformed input (an invalid
// WebSocket frame, a malformed URL) does not stop the relay.

"use strict";

const { spawn } = require("node:child_process");
const net = require("node:net");
const http = require("node:http");
const path = require("node:path");
const WebSocket = require("ws");

const sleep = ms => new Promise(r => setTimeout(r, ms));
let failed = 0;
const check = (ok, what) => {
    if (!ok) failed++;
    console.log((ok ? "ok   " : "FAIL ") + what);
};

/* A free TCP port on this machine. */
function freePort() {
    return new Promise(resolve => {
        const s = net.createServer().listen(0, "127.0.0.1", () => {
            const { port } = s.address();
            s.close(() => resolve(port));
        });
    });
}

/* A WebSocket client that behaves like a worker of the given node. */
function worker(relayPort, node) {
    const ws = new WebSocket(`ws://127.0.0.1:${relayPort}`);
    const w = { ws, msgs: [], data: [] };
    ws.on("message", (d, binary) => {
        if (binary) w.data.push([d.readUInt32BE(0), d.subarray(4).toString()]);
        else w.msgs.push(JSON.parse(d));
    });
    w.open = new Promise(resolve => ws.on("open", () => {
        ws.send(JSON.stringify({ t: "hello", node }));
        resolve();
    }));
    w.send = msg => ws.send(JSON.stringify(msg));
    w.sendData = (cid, text) => {
        const head = Buffer.alloc(4);
        head.writeUInt32BE(cid);
        ws.send(Buffer.concat([head, Buffer.from(text)]));
    };
    w.waitFor = async (pred, ms = 2000) => {
        const end = Date.now() + ms;
        while (Date.now() < end) {
            const m = w.msgs.find(pred);
            if (m) return m;
            await sleep(20);
        }
        return null;
    };
    return w;
}

async function main() {
    const [relayPort, echoPort, exposedPort] = [await freePort(), await freePort(), await freePort()];
    const echo = net.createServer(s => s.on("data", d => s.write(Buffer.concat([Buffer.from("echo:"), d]))))
        .listen(echoPort, "127.0.0.1");
    const relay = spawn(process.execPath, [
        "relay.js", "--port", relayPort, "--web", ".",
        "--allow", "127.0.0.1:" + echoPort, "--expose", exposedPort + "=nodeA:9000",
    ], { cwd: __dirname, stdio: ["ignore", "ignore", "pipe"] });
    let stderr = "";
    relay.stderr.on("data", d => { stderr += d; });
    await sleep(700);

    try {
        const A = worker(relayPort, "nodeA"), B = worker(relayPort, "nodeB"), C = worker(relayPort, "nodeC");
        await Promise.all([A.open, B.open, C.open]);

        A.send({ t: "listen", port: 9000, id: 1 });
        check((await A.waitFor(m => m.t === "listenResult"))?.ok === 1, "nodeA listens on port 9000");

        B.send({ t: "connect", host: "nodeA", port: 9000, id: 2 });
        const cid = (await B.waitFor(m => m.t === "connectResult"))?.cid;
        const incoming = await A.waitFor(m => m.t === "incoming");
        check(cid > 0 && incoming?.cid === cid, "nodeB connects to nodeA:9000");

        B.sendData(cid, "ping");
        await sleep(200);
        check(A.data.some(([c, s]) => c === cid && s === "ping"), "data from nodeB reaches nodeA");
        A.sendData(cid, "pong");
        await sleep(200);
        check(B.data.some(([c, s]) => c === cid && s === "pong"), "data from nodeA reaches nodeB");

        C.sendData(cid, "intruder");
        C.send({ t: "close", cid });
        await sleep(200);
        check(!A.data.some(([, s]) => s === "intruder") && !A.msgs.some(m => m.t === "close"),
            "a third worker can neither send on nor close the connection");

        B.send({ t: "close", cid });
        check((await A.waitFor(m => m.t === "close" && m.cid === cid)) !== null, "closing on nodeB reaches nodeA");

        C.send({ t: "connect", host: "127.0.0.1", port: echoPort, id: 3 });
        const tcp = await C.waitFor(m => m.t === "connectResult" && m.id === 3);
        C.sendData(tcp?.cid, "hi");
        await sleep(300);
        check(C.data.some(([, s]) => s === "echo:hi"), "a worker reaches an allowed TCP host (--allow)");

        C.send({ t: "connect", host: "127.0.0.1", port: relayPort, id: 4 });
        check((await C.waitFor(m => m.t === "connectResult" && m.id === 4))?.cid === 0, "a TCP host that is not allowed is refused");

        const sock = net.connect(exposedPort, "127.0.0.1");
        let received = "";
        sock.on("data", d => { received += d; });
        sock.on("error", () => {});
        const exposed = await A.waitFor(m => m.t === "incoming" && m.cid !== cid);
        sock.write("from-tcp");
        await sleep(300);
        check(A.data.some(([c, s]) => c === exposed?.cid && s === "from-tcp"), "a TCP client reaches nodeA:9000 (--expose)");
        A.sendData(exposed?.cid, "to-tcp");
        await sleep(300);
        check(received === "to-tcp", "nodeA's answer reaches the TCP client");

        let tcpClosed = false;
        sock.on("close", () => { tcpClosed = true; });
        A.ws.close();
        await sleep(300);
        check(tcpClosed, "when nodeA's worker goes away, its connections are closed");

        // A WebSocket handshake followed by an invalid frame (reserved opcode)
        const raw = net.connect(relayPort, "127.0.0.1", () => {
            raw.write("GET / HTTP/1.1\r\nHost: x\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\nSec-WebSocket-Version: 13\r\n\r\n");
            setTimeout(() => raw.write(Buffer.from([0x83, 0x80, 1, 2, 3, 4])), 100);
        });
        raw.on("error", () => {});
        await sleep(500);
        check(relay.exitCode === null, "an invalid WebSocket frame does not stop the relay");

        const status = await new Promise(resolve =>
            http.get(`http://127.0.0.1:${relayPort}/%E0%A4%A`, res => { res.resume(); resolve(res.statusCode); })
                .on("error", () => resolve(null)));
        await sleep(200);
        check(status === 400 && relay.exitCode === null, "a malformed URL gets 400 and does not stop the relay");

        sock.destroy();
        raw.destroy();
        [B, C].forEach(w => w.ws.close());
    } finally {
        relay.kill();
        echo.close();
    }
    if (stderr) console.log(stderr.trim());
    console.log(failed ? `\n${failed} check(s) failed` : "\nall checks passed");
    process.exit(failed ? 1 : 0);
}

main();
