// Runs the programs of a test with the Jolie interpreter on the JVM, as record-jvm.js and bench.js
// need it: one process per program, in a temporary working directory shared by the test.

"use strict";

const fs = require("fs");
const os = require("os");
const net = require("net");
const path = require("path");
const { performance } = require("perf_hooks");
const { spawn, spawnSync, execSync } = require("child_process");
const { testFiles } = require("./manifest");

const WINDOWS = process.platform === "win32";
const SETTLE_MS = 300;

const sleep = ms => new Promise(r => setTimeout(r, ms));

/** The command that starts Jolie: the option, else the JOLIE environment variable, else "jolie". */
function jolieCommand(option) {
    return option || process.env.JOLIE || "jolie";
}

/** Returns the output of "jolie --version", or null if Jolie cannot be started. */
function jolieVersion(jolie) {
    const check = spawnSync(jolie, ["--version"], { encoding: "utf8", shell: WINDOWS, windowsHide: true });
    if (check.error || check.status !== 0) return null;
    return (check.stdout + check.stderr).trim();
}

/**
 * Starts a program; on Windows through the shell, since jolie is a .bat/.cmd script there. Options in
 * the program's "jvmArgs" come before the file name; "jvmFile", if given, replaces the program's file. The run records when it started, when it first
 * wrote to standard output and when it ended.
 */
function start(jolie, program, cwd) {
    const started = performance.now();
    const args = [...(program.jvmArgs || []), path.basename(program.jvmFile || program.file)];
    const child = spawn(jolie, args, { cwd, shell: WINDOWS, windowsHide: true });
    const run = { child, stdout: "", stderr: "", exited: null, times: { started, firstOutput: null, exited: null } };
    child.stdout.on("data", d => {
        if (run.times.firstOutput === null) run.times.firstOutput = performance.now();
        run.stdout += d;
    });
    child.stderr.on("data", d => { run.stderr += d; });
    run.exited = new Promise(resolve => {
        child.on("exit", () => { run.times.exited = performance.now(); resolve(); });
        child.on("error", e => { run.stderr += `[could not start ${jolie}: ${e.message}]\n`; resolve(); });
    });
    child.stdin.on("error", () => {});
    if (program.stdin) child.stdin.write(program.stdin);
    child.stdin.end();
    return run;
}

/** Stops a program and every process it started (the shell, then java, on Windows). */
async function stop(run) {
    if (run.child.exitCode !== null || run.child.pid === undefined) return;
    try {
        if (WINDOWS) execSync(`taskkill /pid ${run.child.pid} /T /F`, { stdio: "ignore" });
        else run.child.kill();
    } catch (e) {
        // already gone
    }
    await Promise.race([run.exited, sleep(5000)]);
}

/** Resolves when something accepts connections on the port, or rejects after the timeout. */
async function waitForPort(port, timeout) {
    const end = Date.now() + timeout;
    while (Date.now() < end) {
        const open = await new Promise(resolve => {
            const s = net.connect(port, "127.0.0.1");
            s.once("connect", () => { s.destroy(); resolve(true); });
            s.once("error", () => resolve(false));
        });
        if (open) return;
        await sleep(100);
    }
    throw new Error(`nothing listens on port ${port} after ${timeout} ms`);
}

/**
 * Runs the programs of a test in order, as the browser harness does: a background program is
 * started and the next one follows once it listens on its port (or after its delay); any other
 * program must end first. Background programs are stopped at the end.
 *
 * @returns {Promise<{ runs: { program, run }[], problem: string | null, cwd: string }>}
 */
async function runTest(jolie, test, { keep = false } = {}) {
    const cwd = fs.mkdtempSync(path.join(os.tmpdir(), "jolie-test-"));
    for (const f of testFiles(test)) fs.copyFileSync(f.source, path.join(cwd, f.name));

    const runs = [];
    let problem = null;
    try {
        for (const program of test.programs) {
            const run = start(jolie, program, cwd);
            runs.push({ program, run });
            if (program.background) {
                if (program.port) {
                    await waitForPort(program.port, test.timeout);
                    if (program.delay) await sleep(program.delay);
                } else {
                    await sleep(program.delay || 1000);
                }
            } else {
                let timer;
                const ended = await Promise.race([
                    run.exited.then(() => true),
                    new Promise(r => { timer = setTimeout(() => r(false), test.timeout); }),
                ]);
                clearTimeout(timer);
                if (!ended) {
                    problem = `${program.name} did not end within ${test.timeout} ms`;
                    break;
                }
            }
        }
        await sleep(SETTLE_MS);
    } catch (e) {
        problem = e.message;
    } finally {
        for (const { run } of runs) await stop(run);
    }
    if (!keep) fs.rmSync(cwd, { recursive: true, force: true });
    return { runs, problem, cwd };
}

module.exports = { jolieCommand, jolieVersion, runTest, start, stop };
