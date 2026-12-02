// Reads tests.json and the command line options shared by record-jvm.js and run-browser.js.
//
// A test is a list of programs run one after the other, sharing one working directory:
//
//   { "name": "sodep",
//     "compare": "tree" | "lines" | "sorted",     how outputs are compared (see lib/compare.js)
//     "streams": ["stdout"],                      which streams are compared ("stdout", "stderr")
//     "normalize": [{ "match": "...", "replace": "..." | null }],   extra rules for this test
//     "files": ["cases/x/helper.ol"],             extra files copied next to the programs
//     "timeout": 60000,
//     "relay": true,                              browser: the programs talk through a relay (bench.js
//                                                 starts one), each as the node named in "node"
//     "programs": [
//       { "file": "cases/sodep/sodep_server.ol",
//         "background": true,     keeps running; stopped when the test ends
//         "port": 8090,           a background program is ready when it listens on this port
//         "delay": 1000,          ... or after this many milliseconds (with "port": this much
//                                 longer, e.g. for the port to be registered at the relay)
//         "node": "server" },     browser, with "relay": the node name of this program's worker
//       { "file": "cases/sodep/sodep_client.ol",
//         "stdin": "text\n",     written to standard input, which is then closed
//         "jvmArgs": ["--service", "Main"],      options for the jolie command (JVM only)
//         "jvmFile": "cases/x/other.ol" } ] }    the program to run instead on the JVM
//
// A program that is not in the background must end before the next one starts. Every program's
// output is compared with the one recorded on the JVM, in expected/<test>/<program>.out.

"use strict";

const fs = require("fs");
const path = require("path");

const ROOT = path.resolve(__dirname, "..");

function parseArgs(argv, spec) {
    const opts = {};
    for (let i = 0; i < argv.length; i++) {
        const a = argv[i];
        if (!a.startsWith("--") || !(a.slice(2) in spec)) throw new Error("unknown option " + a);
        const name = a.slice(2);
        opts[name] = spec[name] === "flag" ? true : argv[++i];
    }
    return opts;
}

function programName(program) {
    return program.name || path.basename(program.file, path.extname(program.file));
}

/**
 * Loads a manifest (tests.json, or bench.json for the benchmarks), applies the defaults and keeps
 * the tests selected with --only (comma separated).
 */
function loadTests(only, file = "tests.json") {
    const manifest = JSON.parse(fs.readFileSync(path.join(ROOT, file), "utf8"));
    const selected = only ? new Set(only.split(",")) : null;
    return manifest.tests
        .filter(t => !selected || selected.has(t.name))
        .map(t => {
            const test = { ...manifest.defaults, ...t };
            test.normalize = [...(manifest.normalize || []), ...(t.normalize || [])];
            test.files = t.files || [];
            test.programs = t.programs.map(p => ({ ...p, name: programName(p) }));
            test.missing = [...test.programs.flatMap(p => [p.file, p.jvmFile].filter(Boolean)), ...test.files]
                .filter(f => !fs.existsSync(path.join(ROOT, f)));
            return test;
        });
}

/** The files a test needs in its working directory: programs and extra files, by base name. */
function testFiles(test) {
    const files = [...test.programs.flatMap(p => [p.file, p.jvmFile].filter(Boolean)), ...test.files];
    return [...new Set(files)].map(f => ({ name: path.basename(f), source: path.join(ROOT, f) }));
}

function expectedDir(test) {
    return path.join(ROOT, "expected", test.name);
}

function actualDir(test) {
    return path.join(ROOT, "actual", test.name);
}

module.exports = { ROOT, parseArgs, loadTests, testFiles, expectedDir, actualDir };
