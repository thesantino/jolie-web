// Compares the performance of the browser build with the Jolie interpreter on the JVM.
//
//   node bench.js [--runs 5] [--warmup 1] [--only name,name] [--dist <folder>] [--jolie <command>]
//                 [--no-jvm] [--no-browser] [--headed]
//
// Every benchmark of bench.json runs --runs times on each platform, after --warmup runs that are not
// counted. Every run is cold: a new JVM process, or a new browser context with new workers. Three
// kinds of numbers are collected:
//
//   startup   for the benchmarks marked "startup": time from starting the process (JVM) or creating
//             the worker (browser) to the program's first output and to its end; in the browser
//             also the time until the interpreter is loaded, split into the steps worker.js
//             measures (loading worker.js, loading the interpreter, initialising, loading the stored
//             files);
//   BENCH     the times the programs measure themselves, printed as "BENCH <name> <ms>": the same
//             work, timed the same way, on both platforms;
//   size      the size of the compiled module (classes.js, or classes.wasm for the WebAssembly
//             build): raw, gzip and brotli.
//
// The benchmarks marked "relay" (sodep-relay, http-relay) run their browser programs as two nodes
// that talk through the relay (../relay/relay.js): bench.js starts one on a free port, without
// configuration file, for the browser runs. On the JVM the same clients run over TCP on localhost
// ("jvmFile"), so the ratio shows what the relay costs compared with the JVM. These benchmarks are
// skipped in the browser when the relay's dependencies are not installed (npm install in ../relay).
//
// Programs also print "CHECK <name> <value>" lines, which must agree between the platforms: a
// benchmark that computes something else in the browser is reported.
//
// The results go to bench-results/<date-time>/: summary.md (the table, with the environment) and
// raw.csv (every run). The table shows the median of the runs, with the minimum and maximum.

"use strict";

const fs = require("fs");
const os = require("os");
const net = require("net");
const { spawn } = require("child_process");
const path = require("path");
const zlib = require("zlib");
const { parseArgs, loadTests, ROOT } = require("./lib/manifest");
const { splitBrowserOutput } = require("./lib/compare");
const { jolieCommand, jolieVersion, runTest: runJvm } = require("./lib/jvm");
const { openBrowser } = require("./lib/browser");

const opts = parseArgs(process.argv.slice(2), {
    runs: "value", warmup: "value", only: "value", dist: "value", jolie: "value",
    "no-jvm": "flag", "no-browser": "flag", headed: "flag",
});
const RUNS = parseInt(opts.runs || "5", 10);
const WARMUP = parseInt(opts.warmup || "1", 10);
const DIST = path.resolve(opts.dist || path.join(ROOT, "..", "target", "teavm-js"));
const JOLIE = jolieCommand(opts.jolie);

/* One measurement: benchmark, metric, platform, run number, milliseconds. */
const results = [];
/* The CHECK values of the first counted run, by platform, benchmark and name. */
const checks = { jvm: {}, browser: {} };
const problems = [];

/** Collects the BENCH and CHECK lines of a program's standard output. */
function collect(platform, test, run, stdout) {
    let found = 0;
    for (const line of stdout.replace(/\r\n?/g, "\n").split("\n")) {
        let m = /^BENCH (\S+) (\d+)\s*$/.exec(line);
        if (m) {
            found++;
            if (run >= 0) results.push({ bench: test.name, metric: m[1], platform, run, ms: Number(m[2]) });
            continue;
        }
        m = /^CHECK (\S+) (.*)$/.exec(line);
        if (m && run === 0) {
            (checks[platform][test.name] ||= {})[m[1]] = m[2].trim();
        }
    }
    return found;
}

function record(platform, test, run, metric, ms) {
    if (run >= 0 && ms !== null && ms !== undefined) {
        results.push({ bench: test.name, metric, platform, run, ms: Math.round(ms * 10) / 10 });
    }
}

/* run < 0 marks a warm-up run, whose numbers are not kept. */
async function benchJvm(test, run) {
    const { runs, problem } = await runJvm(JOLIE, test);
    if (problem) return problem;
    let found = 0;
    let errors = "";
    for (const { program, run: r } of runs) {
        found += collect("jvm", test, run, r.stdout);
        errors += r.stderr;
        if (test.startup && !program.background) {
            record("jvm", test, run, "first-output", r.times.firstOutput - r.times.started);
            record("jvm", test, run, "total", r.times.exited - r.times.started);
        }
    }
    return found === 0 && !test.startup ? "no BENCH lines in the output" + excerpt(errors) : null;
}

async function benchBrowser(session, test, run, relay) {
    if (test.relay && !relay) return "no relay (run npm install in ../relay)";
    const result = await session.runTest(test, test.relay ? relay.url : undefined);
    if (result.problem) return result.problem;
    if (result.pageErrors.length) return "page error: " + result.pageErrors[0];
    let found = 0;
    let errors = "";
    for (const program of test.programs) {
        const streams = splitBrowserOutput(result.outputs[program.name] || "", program.name);
        const stdout = streams.stdout;
        errors += streams.stderr + "\n" + streams.log + "\n" + stdout;
        found += collect("browser", test, run, stdout);
        const t = result.times[program.name];
        if (test.startup && !program.background && t) {
            record("browser", test, run, "first-output", t.firstOutput);
            record("browser", test, run, "total", t.exited);
            record("browser", test, run, "module-loaded", t.ready);
            // The worker's own marks (worker.js), when the build sends them
            const w = t.worker, st = t.started;
            if (w) {
                record("browser", test, run, "· load worker.js", w.scriptStart);
                record("browser", test, run, "· load the interpreter", w.module - w.fastTimeout);
                record("browser", test, run, "· initialise (netEnable)", w.netEnabled - w.module);
            }
            if (st) record("browser", test, run, "· load stored files", st.preloaded - st.preloadStart);
        }
    }
    return found === 0 && !test.startup ? "no BENCH lines in the output" + excerpt(errors) : null;
}

/* A free TCP port of this machine. */
function freePort() {
    return new Promise((resolve, reject) => {
        const s = net.createServer().listen(0, "127.0.0.1", () => {
            const port = s.address().port;
            s.close(() => resolve(port));
        }).on("error", reject);
    });
}

/**
 * Starts the relay for the benchmarks marked "relay", or returns null if its dependencies are not
 * installed. It runs in a temporary folder, so that no relay.config.json is picked up.
 *
 * @returns {Promise<{ url: string, close: function(): Promise<void> } | null>}
 */
async function startRelay() {
    const dir = path.join(ROOT, "..", "relay");
    if (!fs.existsSync(path.join(dir, "node_modules", "ws"))) return null;
    const port = await freePort();
    const cwd = fs.mkdtempSync(path.join(os.tmpdir(), "jolie-relay-"));
    const child = spawn(process.execPath, [path.join(dir, "relay.js"), "--port", String(port)], { cwd, windowsHide: true });
    let output = "";
    await new Promise((resolve, reject) => {
        const timer = setTimeout(() => reject(new Error("the relay did not start: " + output.trim())), 10000);
        child.stdout.on("data", d => {
            output += d;
            if (output.includes("relay on port")) { clearTimeout(timer); resolve(); }
        });
        child.stderr.on("data", d => { output += d; });
        child.on("exit", () => { clearTimeout(timer); reject(new Error("the relay ended: " + output.trim())); });
    });
    child.stdout.removeAllListeners("data");
    child.stdout.resume();      // its log is not needed, but must not fill the pipe
    return {
        url: "ws://127.0.0.1:" + port,
        // On Windows the folder stays locked until the process has ended, so wait for it first
        close: async () => {
            child.removeAllListeners("exit");
            const ended = new Promise(resolve => child.once("exit", resolve));
            child.kill();
            await Promise.race([ended, new Promise(r => setTimeout(r, 5000))]);
            try {
                fs.rmSync(cwd, { recursive: true, force: true });
            } catch (e) {
                // still locked: an empty temporary folder can stay
            }
        },
    };
}

/* The first lines of what a failed program printed, to show why it failed. */
function excerpt(text) {
    const lines = text.replace(/\r\n?/g, "\n").split("\n").map(l => l.trim()).filter(Boolean).slice(0, 4);
    return lines.length ? ": " + lines.join(" | ") : "";
}

async function benchAll(platform, tests, runOne) {
    for (const test of tests) {
        process.stdout.write(`${platform.padEnd(8)} ${test.name.padEnd(18)}`);
        for (let run = -WARMUP; run < RUNS; run++) {
            const problem = await runOne(test, run);
            if (problem) {
                problems.push(`${platform} ${test.name}: ${problem}`);
                process.stdout.write(" x");
                break;
            }
            process.stdout.write(run < 0 ? " w" : " .");
        }
        process.stdout.write("\n");
    }
}

function moduleSize() {
    // The JavaScript build (classes.js) or the WebAssembly build (classes.wasm)
    const name = ["classes.js", "classes.wasm"].find(n => fs.existsSync(path.join(DIST, n)));
    if (!name) return null;
    const data = fs.readFileSync(path.join(DIST, name));
    return {
        name,
        raw: data.length,
        gzip: zlib.gzipSync(data, { level: 9 }).length,
        brotli: zlib.brotliCompressSync(data, { params: { [zlib.constants.BROTLI_PARAM_QUALITY]: 11 } }).length,
    };
}

function stats(values) {
    const v = [...values].sort((a, b) => a - b);
    const mid = Math.floor(v.length / 2);
    const median = v.length % 2 ? v[mid] : (v[mid - 1] + v[mid]) / 2;
    return { median, min: v[0], max: v[v.length - 1], n: v.length };
}

function fmt(s) {
    if (!s) return "-";
    const r = x => (x >= 100 ? Math.round(x) : Math.round(x * 10) / 10);
    return `${r(s.median)} (${r(s.min)}-${r(s.max)})`;
}

/** The summary table, in Markdown: one row per benchmark and metric, benchmarks in manifest order. */
function summary(tests) {
    const rows = [];
    const order = name => tests.findIndex(t => t.name === name);
    const keys = [...new Set(results.map(r => r.bench + "\u0000" + r.metric))]
        .map((key, i) => ({ key, i, bench: order(key.split("\u0000")[0]) }))
        .sort((a, b) => a.bench - b.bench || a.i - b.i)
        .map(k => k.key);
    for (const key of keys) {
        const [bench, metric] = key.split("\u0000");
        const of = platform => {
            const v = results.filter(r => r.bench === bench && r.metric === metric && r.platform === platform);
            return v.length ? stats(v.map(r => r.ms)) : null;
        };
        const jvm = of("jvm"), browser = of("browser");
        const ratio = jvm && browser && jvm.median > 0 ? (browser.median / jvm.median).toFixed(1) + "x" : "-";
        rows.push(`| ${bench} | ${metric} | ${fmt(jvm)} | ${fmt(browser)} | ${ratio} |`);
    }
    return [
        "| benchmark | metric | JVM, ms | browser, ms | browser / JVM |",
        "|---|---|---|---|---|",
        ...rows,
    ].join("\n");
}

/** CHECK values that differ between the platforms. */
function checkMismatches() {
    const out = [];
    for (const bench of Object.keys(checks.jvm)) {
        for (const [name, value] of Object.entries(checks.jvm[bench])) {
            const other = checks.browser[bench]?.[name];
            if (other !== undefined && other !== value) out.push(`${bench} ${name}: JVM ${value}, browser ${other}`);
        }
    }
    return out;
}

async function main() {
    const tests = loadTests(opts.only, "bench.json").filter(t => {
        if (t.missing.length) console.log(`SKIP ${t.name} (missing ${t.missing.join(", ")})`);
        return !t.missing.length;
    });
    const env = [
        `date: ${new Date().toISOString()}`,
        `machine: ${os.cpus()[0]?.model || "?"}, ${os.cpus().length} logical CPUs, ${Math.round(os.totalmem() / 2 ** 30)} GB, ${os.type()} ${os.release()}`,
        `node: ${process.version}`,
        `runs: ${RUNS} counted, ${WARMUP} warm-up, each in a new process (JVM) or browser context (browser)`,
    ];

    if (!opts["no-jvm"]) {
        const version = jolieVersion(JOLIE);
        if (version === null) {
            console.error(`cannot run "${JOLIE} --version": is Jolie installed? (set --jolie or JOLIE, or use --no-jvm)`);
            process.exit(2);
        }
        env.push(`JVM: ${version.split("\n")[0]}`);
        await benchAll("jvm", tests, (test, run) => benchJvm(test, run));
    }
    if (!opts["no-browser"]) {
        const relay = tests.some(t => t.relay) ? await startRelay() : null;
        if (relay) env.push(`relay: ../relay/relay.js on ${relay.url}, on this machine`);
        const session = await openBrowser(DIST, { headed: opts.headed });
        env.push(`browser: Chromium ${session.version} (headless${opts.headed ? " off" : ""}), build in ${DIST}`);
        try {
            await benchAll("browser", tests, (test, run) => benchBrowser(session, test, run, relay));
        } finally {
            await session.close();
            await relay?.close();
        }
    }

    const size = moduleSize();
    const sizeLine = size
        ? `${size.name}: ${(size.raw / 1024).toFixed(0)} KiB, gzip ${(size.gzip / 1024).toFixed(0)} KiB, brotli ${(size.brotli / 1024).toFixed(0)} KiB`
        : "classes.js / classes.wasm: not found";
    const table = summary(tests);
    const mismatches = checkMismatches();

    const text = [
        "# Jolie: browser build compared with the JVM",
        "",
        ...env.map(l => "- " + l),
        "- " + sizeLine,
        "",
        "Times in milliseconds: median of the runs, with minimum and maximum in brackets.",
        "",
        table,
        "",
        ...(mismatches.length ? ["## CHECK values that differ", "", ...mismatches.map(m => "- " + m), ""] : []),
        ...(problems.length ? ["## Problems", "", ...problems.map(p => "- " + p), ""] : []),
    ].join("\n");

    const dir = path.join(ROOT, "bench-results", new Date().toISOString().replace(/[:.]/g, "-").slice(0, 19));
    fs.mkdirSync(dir, { recursive: true });
    fs.writeFileSync(path.join(dir, "summary.md"), text + "\n");
    fs.writeFileSync(path.join(dir, "raw.csv"), "benchmark,metric,platform,run,ms\n"
        + results.map(r => [r.bench, r.metric, r.platform, r.run, r.ms].join(",")).join("\n") + "\n");

    console.log("\n" + text);
    console.log(`saved in ${path.relative(process.cwd(), dir) || dir}`);
    process.exit(problems.length || mismatches.length ? 1 : 0);
}

main();
