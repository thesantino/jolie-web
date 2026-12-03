// Runs the programs of a test in headless Chromium against the browser build, as run-browser.js and
// bench.js need it: a local web server for the build and the harness page, and a new browser
// context (fresh storage, no worker left over) for every test.

"use strict";

const fs = require("fs");
const path = require("path");
const { ROOT, testFiles } = require("./manifest");
const { startServer } = require("./static-server");

function loadPlaywright() {
    try {
        return require("playwright");
    } catch (e) {
        console.error("Playwright is missing: run \"npm install\" and \"npx playwright install chromium\" in this folder.");
        process.exit(2);
    }
}

/** What the harness needs to run a test: program sources and extra files (as base64). */
function payload(test, relay) {
    const extra = new Set(test.files.map(f => path.basename(f)));
    return {
        timeout: test.timeout,
        programs: test.programs.map(p => ({
            name: p.name,
            source: fs.readFileSync(path.join(ROOT, p.file), "utf8"),
            background: !!p.background,
            port: p.port,
            delay: p.delay,
            stdin: p.stdin,
            node: test.relay ? p.node : undefined,
            relay: test.relay ? relay : undefined,
        })),
        files: testFiles(test)
            .filter(f => extra.has(f.name))
            .map(f => ({ name: f.name, base64: fs.readFileSync(f.source).toString("base64") })),
    };
}

/**
 * Starts the web server and the browser.
 *
 * @param {string} dist  the build to serve
 * @param {{ headed?: boolean, overlay?: string | string[] }} options  overlay: folders served at "/"
 *        too, in order, for the paths the build does not have
 * @returns {Promise<{ runTest: function(object, string=): Promise<object>, runPayload: function(object):
 *          Promise<object>, close: function(): Promise<void>, version: string }>} runTest( test, relay )
 *          resolves to { outputs, times, problem, pageErrors }; relay is the WebSocket URL of a relay,
 *          for the tests marked "relay"; runPayload does the same for a test already in the form the
 *          harness receives
 */
async function openBrowser(dist, { headed = false, overlay = null } = {}) {
    if (!fs.existsSync(path.join(dist, "worker.js"))) {
        console.error(`no build in ${dist} (worker.js missing): build first, or pass --dist`);
        process.exit(2);
    }
    const { chromium } = loadPlaywright();
    const server = await startServer(dist, path.join(ROOT, "harness"), overlay);
    const browser = await chromium.launch({ headless: !headed });

    async function runTest(test, relay) {
        return runPayload(payload(test, relay));
    }

    /* Runs a test given as the harness receives it (see payload): programs with their sources. */
    async function runPayload(data) {
        const context = await browser.newContext();
        const page = await context.newPage();
        const pageErrors = [];
        page.on("pageerror", e => pageErrors.push(e.message));
        try {
            await page.goto(server.url + "/__harness/index.html");
            await page.waitForFunction(() => window.harnessReady === true);
            const result = await page.evaluate(t => window.runTest(t), data);
            return { ...result, pageErrors };
        } catch (e) {
            return { outputs: {}, times: {}, problem: "harness: " + e.message, pageErrors };
        } finally {
            await context.close();
        }
    }

    async function close() {
        await browser.close();
        await server.close();
    }

    return { runTest, runPayload, close, version: browser.version() };
}

module.exports = { openBrowser };
