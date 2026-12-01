// Runs every test in headless Chromium against the browser build and compares each program's output
// with the one recorded on the JVM (expected/, see record-jvm.js). The browser outputs are written to
// actual/<test>/<program>.out, so they can be inspected after a failure.
//
//   node run-browser.js [--only name,name] [--dist <folder>] [--headed] [--verbose]
//
// --dist     the build output (default: ../target/teavm-js, built with
//            mvn -pl jolie-browser -DskipTests process-classes)
// --headed   show the browser window (its DevTools show the workers' consoles)
// --verbose  print every program's output, also when the test passes
//
// Exit code: 0 if every test passed, 1 otherwise.

"use strict";

const fs = require("fs");
const path = require("path");
const { parseArgs, loadTests, expectedDir, actualDir, ROOT } = require("./lib/manifest");
const { compare, splitBrowserOutput } = require("./lib/compare");
const { openBrowser } = require("./lib/browser");

const opts = parseArgs(process.argv.slice(2), { only: "value", dist: "value", headed: "flag", verbose: "flag" });
const DIST = path.resolve(opts.dist || path.join(ROOT, "..", "target", "teavm-js"));

/** Compares the outputs of one test; returns the list of failures (empty if it passed). */
function check(test, outputs) {
    const failures = [];
    for (const program of test.programs) {
        const raw = outputs[program.name] ?? "";
        const actual = splitBrowserOutput(raw, program.name);
        const dir = expectedDir(test);
        for (const stream of test.streams) {
            const file = path.join(dir, program.name + (stream === "stdout" ? ".out" : ".err"));
            if (!fs.existsSync(file)) {
                failures.push({ program: program.name, stream, diff: ["(no recorded JVM output: run node record-jvm.js)"] });
                continue;
            }
            const result = compare(fs.readFileSync(file, "utf8"), actual[stream], { mode: test.compare, rules: test.normalize });
            if (!result.equal) failures.push({ program: program.name, stream, diff: result.diff });
        }
    }
    return failures;
}

function saveActual(test, outputs) {
    const dir = actualDir(test);
    fs.rmSync(dir, { recursive: true, force: true });
    fs.mkdirSync(dir, { recursive: true });
    for (const [name, text] of Object.entries(outputs)) fs.writeFileSync(path.join(dir, name + ".out"), text);
}

function indent(text) {
    return text.split("\n").map(l => "         | " + l).join("\n");
}

async function main() {
    const session = await openBrowser(DIST, { headed: opts.headed });
    const counts = { pass: 0, fail: 0, skip: 0 };
    const started = Date.now();

    try {
        for (const test of loadTests(opts.only)) {
            if (test.missing.length) {
                console.log(`SKIP  ${test.name} (missing ${test.missing.join(", ")})`);
                counts.skip++;
                continue;
            }
            const t0 = Date.now();
            const result = await session.runTest(test);
            const ms = Date.now() - t0;
            saveActual(test, result.outputs);

            const failures = check(test, result.outputs);
            if (result.problem) failures.unshift({ program: "-", stream: "-", diff: [result.problem] });
            for (const e of result.pageErrors) failures.push({ program: "-", stream: "page", diff: [e] });

            const ok = failures.length === 0;
            counts[ok ? "pass" : "fail"]++;
            console.log(`${ok ? "PASS" : "FAIL"}  ${test.name} (${ms} ms)`);
            for (const f of failures) {
                console.log(`      ${f.program} [${f.stream}]   - JVM   + browser`);
                console.log(f.diff.map(l => "        " + l).join("\n"));
            }
            if (opts.verbose || !ok) {
                for (const [name, text] of Object.entries(result.outputs)) {
                    if (!opts.verbose && !failures.some(f => f.program === name)) continue;
                    console.log(`      ${name} (raw browser output):\n${indent(text.trimEnd())}`);
                }
            }
        }
    } finally {
        await session.close();
    }

    const secs = ((Date.now() - started) / 1000).toFixed(1);
    console.log(`\n${counts.pass} passed, ${counts.fail} failed, ${counts.skip} skipped (${secs} s)`);
    process.exit(counts.fail ? 1 : 0);
}

main();
