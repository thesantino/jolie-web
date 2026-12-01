// Records the reference outputs: runs every test with the Jolie interpreter on the JVM and stores
// what each program prints in expected/<test>/<program>.out (standard output) and .err (standard
// error). Run it again whenever a test program changes, then commit the expected/ folder.
//
//   node record-jvm.js [--only name,name] [--jolie <command>] [--keep]
//
// --jolie   the command that starts Jolie (default: the JOLIE environment variable, or "jolie")
// --keep    keep the temporary working directories, to inspect the files the programs wrote

"use strict";

const fs = require("fs");
const path = require("path");
const { parseArgs, loadTests, expectedDir, ROOT } = require("./lib/manifest");
const { jolieCommand, jolieVersion, runTest } = require("./lib/jvm");

const opts = parseArgs(process.argv.slice(2), { only: "value", jolie: "value", keep: "flag" });
const JOLIE = jolieCommand(opts.jolie);

async function record(test) {
    const { runs, problem, cwd } = await runTest(JOLIE, test, { keep: opts.keep });
    const dir = expectedDir(test);
    fs.rmSync(dir, { recursive: true, force: true });
    fs.mkdirSync(dir, { recursive: true });
    for (const { program, run } of runs) {
        fs.writeFileSync(path.join(dir, program.name + ".out"), run.stdout);
        fs.writeFileSync(path.join(dir, program.name + ".err"), run.stderr);
    }
    if (opts.keep) console.log(`         files in ${cwd}`);
    return problem;
}

async function main() {
    const version = jolieVersion(JOLIE);
    if (version === null) {
        console.error(`cannot run "${JOLIE} --version": is Jolie installed? (set --jolie or JOLIE)`);
        process.exit(2);
    }
    console.log("recording with " + version);
    fs.mkdirSync(path.join(ROOT, "expected"), { recursive: true });
    fs.writeFileSync(path.join(ROOT, "expected", "VERSION.txt"), version + "\n");

    let failed = 0;
    for (const test of loadTests(opts.only)) {
        if (test.missing.length) {
            console.log(`SKIP     ${test.name} (missing ${test.missing.join(", ")})`);
            continue;
        }
        if (test.record === false) {
            console.log(`SKIP     ${test.name} (recorded by hand)`);
            continue;
        }
        const problem = await record(test);
        if (problem) failed++;
        console.log(`${problem ? "PROBLEM " : "RECORDED"} ${test.name}${problem ? ": " + problem : ""}`);
    }
    process.exit(failed ? 1 : 0);
}

main();
