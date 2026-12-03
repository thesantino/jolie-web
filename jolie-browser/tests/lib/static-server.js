// A static web server for the test run: the build output (target/teavm-js) at "/", the test harness
// at "/__harness/", and optionally more folders, also at "/", for what the build does not have
// (run-upstream.js serves Jolie's test folder and the repository this way). It behaves like the relay's --web option: folders without "/" are redirected and
// folders without index.html are listed, which the browser file system (HttpFileSystem) relies on.

"use strict";

const fs = require("fs");
const http = require("http");
const path = require("path");

const TYPES = {
    ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".mjs": "text/javascript; charset=utf-8",
    ".json": "application/json", ".map": "application/json", ".css": "text/css", ".wasm": "application/wasm",
    ".ol": "text/plain; charset=utf-8", ".iol": "text/plain; charset=utf-8", ".txt": "text/plain; charset=utf-8",
};

function resolveIn(root, urlPath) {
    const file = path.resolve(root, "." + decodeURIComponent(urlPath));
    return file === root || file.startsWith(root + path.sep) ? file : null;
}

/**
 * Starts the server on a free local port; resolves to { url, close }. A path that is not in the build
 * is looked up in the overlay folders, in order (a folder, or an array of them).
 */
function startServer(distDir, harnessDir, overlayDirs) {
    const dist = path.resolve(distDir), harness = path.resolve(harnessDir);
    const overlays = [].concat(overlayDirs || []).map(d => path.resolve(d));
    const server = http.createServer((req, res) => {
        const url = new URL(req.url, "http://x");
        const inHarness = url.pathname.startsWith("/__harness/");
        let file = inHarness
            ? resolveIn(harness, url.pathname.substring("/__harness".length))
            : resolveIn(dist, url.pathname);
        if (!inHarness && url.pathname !== "/" && file && !fs.existsSync(file)) {
            for (const overlay of overlays) {
                const candidate = resolveIn(overlay, url.pathname);
                if (candidate && fs.existsSync(candidate)) { file = candidate; break; }
            }
        }
        if (!file) { res.writeHead(403); res.end(); return; }
        fs.stat(file, (err, st) => {
            if (err) { res.writeHead(404); res.end(); return; }
            if (st.isDirectory()) {
                if (!url.pathname.endsWith("/")) {
                    res.writeHead(301, { location: url.pathname + "/" + url.search });
                    res.end();
                    return;
                }
                const index = path.join(file, "index.html");
                if (fs.existsSync(index)) return send(index);
                res.writeHead(200, { "content-type": "text/plain; charset=utf-8" });
                res.end(req.method === "HEAD" ? undefined : fs.readdirSync(file).join("\n"));
                return;
            }
            send(file);
        });
        function send(f) {
            res.writeHead(200, {
                "content-type": TYPES[path.extname(f).toLowerCase()] || "application/octet-stream",
                "cache-control": "no-store",
            });
            if (req.method === "HEAD") res.end();
            else fs.createReadStream(f).pipe(res);
        }
    });
    return new Promise((resolve, reject) => {
        server.once("error", reject);
        server.listen(0, "127.0.0.1", () => resolve({
            url: `http://127.0.0.1:${server.address().port}`,
            close: () => new Promise(r => server.close(r)),
        }));
    });
}

module.exports = { startServer };
