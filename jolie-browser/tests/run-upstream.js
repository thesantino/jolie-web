// Runs the tests that come with the Jolie interpreter (the "test" folder of the Jolie repository) on
// the JVM and in the browser build, and reports which pass on each.
//
//   node run-upstream.js [--jolie-tests <folder>] [--only <names>] [--no-jvm] [--no-browser]
//                        [--dist <build>] [--timeout <ms>] [--jolie <command>] [--headed]
//
// Jolie's own driver (test/test.ol) embeds each test unit, a service with a test operation, and calls
// it: the unit passes if the call returns, and fails with a fault (TestFailed, a timeout, any other)
// otherwise. These units check their own results, so no recorded output is needed. This script does
// the same, one unit at a time, with a small driver (see DRIVER) that runs unchanged on both
// platforms:
//   JVM      jolie driver.ol, in the test folder, as Jolie's build runs the tests;
//   browser  the driver as a program of the test harness, with the repository served at "/" next to
//            the build and the test folder as working directory (e.g. "/test"), so that the units find
//            their files at the same relative paths as on the JVM, also those outside the test folder
//            ("../README.md", imports from "...tools"). Logged errors include their stack trace, for
//            failures.txt.
// Every unit runs in a new process (JVM) or a new browser context (browser).
//
// --only takes names ("primitives/for.ol" or just "for"), separated by commas. Units that need what
// the browser cannot offer are listed in SKIP and not run in the browser (they still run on the JVM).
// The results are printed and written to upstream-results/results.md.

"use strict";

const fs = require("fs");
const os = require("os");
const path = require("path");
const { spawn } = require("child_process");
const { parseArgs, ROOT } = require("./lib/manifest");
const { jolieCommand, jolieVersion, stop } = require("./lib/jvm");
const { openBrowser } = require("./lib/browser");

const opts = parseArgs(process.argv.slice(2), {
    "jolie-tests": "value", only: "value", "no-jvm": "flag", "no-browser": "flag",
    dist: "value", timeout: "value", jolie: "value", headed: "flag",
});
const TESTS = path.resolve(ROOT, opts["jolie-tests"] || "../../test");
const DIST = path.resolve(ROOT, opts.dist || "../target/teavm-js");
const TIMEOUT = Number(opts.timeout || 60000);
const OUT = path.join(ROOT, "upstream-results");
const WINDOWS = process.platform === "win32";

// The folders of Jolie's driver, in its order
const DIRS = ["primitives", "library", "extensions", "services", "tools"];

// Units the browser cannot run, and why. They are reported as skipped in the browser column.
const SKIP = {
    "primitives/embedded_js.ol": "embeds JavaScript code (a script engine on the JVM)",
    "library/database.ol": "Database service (JDBC)",
    "library/embedded-database.ol": "Database service (JDBC)",
    "library/xml_utils.ol": "XML (stubs only)",
    "library/mustache.ol": "Mustache service (library not ported)",
    "library/json-schema.ol": "JSON Schema validation (removed: reflection-based library)",
    "extensions/localsocket.ol": "local (Unix domain) sockets",
    "extensions/soap.ol": "SOAP (XML)",
    "extensions/soap_server_concurrent_calls.ol": "SOAP (XML)",
    "extensions/server.ol": "SOAP (XML)",
    "extensions/xmlrpc.ol": "XML-RPC (XML)",
    "extensions/http_template.ol": "http with format xml (XML)",
    "library/json_utils.ol": "also tests validateJson (removed, see json-schema)",
    "primitives/import.ol": "JAP archives (jap: URLs and zip file systems)",
    "primitives/jap.ol": "JAP archives (jap: URLs and zip file systems)",
    "primitives/jap-new-syntax.ol": "JAP archives (jap: URLs and zip file systems)",
    "library/joliemock.ol": "JolieMock uses the Mustache service (library not ported)",
    "library/metarender-code.ol": "MetaRenderCode uses the Mustache service (library not ported)",
    "library/files.ol": "also reads a file with format xml (XML)",
    "primitives/redirection.ol": "http with its default format, xml (XML)",
    "extensions/http_cookies.ol": "http with its default format, xml (XML)",
    "extensions/http_osc.ol": "http with its default format, xml (XML)",
    "extensions/http_features.ol": "http with its default format, xml (XML)",
    "extensions/http_get.ol": "http with its default format, xml (XML)",
    "extensions/http_post.ol": "http with its default format, xml (XML)",
    "library/openapi.ol": "also uses validateJson (removed, see json-schema)",
    "extensions/include_http.ol": "includes a file from an http URL served by a Jolie program: the browser fetches URLs itself, outside the virtual network",
    "services/joliemock.ol": "JolieMock uses the Mustache service (library not ported)",
};

/*
 * The driver: Jolie's test.ol for a single unit, in the same module syntax, with the test interface
 * declared here (as in test-unit.ol) so that it can live outside the test folder on the JVM. It prints
 * one line: PASSED, or FAILED with the fault.
 */
function driver(unit) {
    return `from console import Console
from runtime import Runtime

interface TestUnitInterface {
RequestResponse:
	test( void )( void ) throws TestFailed( any )
}

service Main {
	outputPort TestUnit {
		interfaces: TestUnitInterface
	}

	embed Console as Console
	embed Runtime as Runtime

	main {
		scope( s ) {
			install( TestFailed => println@Console( "FAILED (TestFailed): " + s.TestFailed )() )
			install( Timeout => println@Console( "FAILED (Timeout)" )() )
			install( default => println@Console( "FAILED (" + s.default + "): " + s.( s.default ) )() )
			loadEmbeddedService@Runtime( {
				type = "Jolie"
				service = "Main"
				filepath = "${unit}"
			} )( TestUnit.location )
			test@TestUnit()()
			println@Console( "PASSED" )()
			callExit@Runtime( TestUnit.location )()
		}
	}
}
`;
}

/* PASSED / FAILED / ERROR (no verdict line), with the lines worth showing. */
function verdict(output, problem) {
    const lines = output.split(/\r?\n/);
    const line = lines.find(l => /^(PASSED|FAILED)/.test(l));
    if (line && line.startsWith("PASSED")) return { status: "pass" };
    const detail = line || problem || lines.filter(l => l.trim()).slice(-3).join(" / ") || "no output";
    return { status: line ? "fail" : "error", detail: detail.slice(0, 300) };
}

/* ------------------------------------------------------------------------------- units */

function units() {
    const all = [];
    for (const dir of DIRS) {
        const folder = path.join(TESTS, dir);
        if (!fs.existsSync(folder)) continue;
        for (const f of fs.readdirSync(folder).filter(f => f.endsWith(".ol")).sort()) all.push(dir + "/" + f);
    }
    if (!opts.only) return all;
    const wanted = opts.only.split(",").map(s => s.trim()).filter(Boolean);
    return all.filter(u => wanted.some(w => u === w || u === w + ".ol" || path.basename(u, ".ol") === w));
}

/* ------------------------------------------------------------------------------- JVM */

async function runJvm(jolie, unit, driverFile) {
    fs.writeFileSync(driverFile, driver(unit));
    const q = s => (WINDOWS ? `"${s}"` : s);
    const child = spawn(jolie, [q(driverFile)], { cwd: TESTS, shell: WINDOWS, windowsHide: true });
    const run = { child, out: "" };
    child.stdout.on("data", d => { run.out += d; });
    child.stderr.on("data", d => { run.out += d; });
    child.stdin.end();
    run.exited = new Promise(resolve => {
        child.on("exit", resolve);
        child.on("error", e => { run.out += `could not start ${jolie}: ${e.message}\n`; resolve(); });
    });
    const t0 = Date.now();
    const timedOut = await Promise.race([run.exited.then(() => false), new Promise(r => setTimeout(() => r(true), TIMEOUT))]);
    if (timedOut) await stop(run);
    return { ...verdict(run.out, timedOut ? `did not end within ${TIMEOUT} ms` : null), ms: Date.now() - t0, output: run.out };
}

/* ------------------------------------------------------------------------------- browser */

async function runBrowser(session, unit) {
    const t0 = Date.now();
    const result = await session.runPayload({
        timeout: TIMEOUT,
        programs: [{ name: "driver", source: driver(unit), background: false, stackTraces: true, dir: "/" + path.basename(TESTS) }],
        files: [],
    });
    const output = result.outputs.driver || "";
    return { ...verdict(output, result.problem), ms: Date.now() - t0, output };
}

/* ------------------------------------------------------------------------------- report */

const MARK = { pass: "pass", fail: "FAIL", error: "ERROR", skip: "skip", "-": "-" };

function cell(r) {
    return r ? MARK[r.status] : "-";
}

async function main() {
    if (!fs.existsSync(path.join(TESTS, "TestUnit.iol"))) {
        console.error(`Jolie's test folder not found in ${TESTS}: pass --jolie-tests <folder>`);
        process.exit(2);
    }
    const list = units();
    const results = list.map(unit => ({ unit, jvm: null, browser: null }));
    const env = [`tests: ${TESTS}`];

    if (!opts["no-jvm"]) {
        const jolie = jolieCommand(opts.jolie);
        const version = jolieVersion(jolie);
        if (!version) {
            console.error(`cannot start "${jolie}": install Jolie, or pass --jolie, or use --no-jvm`);
            process.exit(2);
        }
        env.push(`JVM: ${version.split("\n")[0]}`);
        const dir = fs.mkdtempSync(path.join(os.tmpdir(), "jolie-upstream-"));
        const driverFile = path.join(dir, "driver.ol");
        try {
            for (const r of results) {
                r.jvm = await runJvm(jolie, r.unit, driverFile);
                console.log(`jvm      ${cell(r.jvm).padEnd(5)} ${r.unit} (${r.jvm.ms} ms)${r.jvm.detail ? "  " + r.jvm.detail : ""}`);
            }
        } finally {
            fs.rmSync(dir, { recursive: true, force: true });
        }
    }

    if (!opts["no-browser"]) {
        const session = await openBrowser(DIST, { headed: opts.headed, overlay: path.dirname(TESTS) });
        env.push(`browser: Chromium ${session.version}, build in ${DIST}`);
        try {
            for (const r of results) {
                if (SKIP[r.unit]) {
                    r.browser = { status: "skip", detail: SKIP[r.unit] };
                } else {
                    r.browser = await runBrowser(session, r.unit);
                }
                console.log(`browser  ${cell(r.browser).padEnd(5)} ${r.unit}${r.browser.ms ? ` (${r.browser.ms} ms)` : ""}${r.browser.detail ? "  " + r.browser.detail : ""}`);
            }
        } finally {
            await session.close();
        }
    }

    // Summary and report
    const count = (side, status) => results.filter(r => r[side] && r[side].status === status).length;
    const summary = side => `${count(side, "pass")} passed, ${count(side, "fail") + count(side, "error")} failed, ${count(side, "skip")} skipped`;
    console.log("");
    if (!opts["no-jvm"]) console.log(`JVM:     ${summary("jvm")}`);
    if (!opts["no-browser"]) {
        console.log(`browser: ${summary("browser")}`);
        const both = results.filter(r => r.jvm && r.jvm.status === "pass" && r.browser && r.browser.status !== "skip");
        if (both.length) console.log(`         of the ${both.length} units that pass on the JVM and run in the browser, ${both.filter(r => r.browser.status === "pass").length} pass in the browser`);
    }

    fs.mkdirSync(OUT, { recursive: true });
    const md = [
        "# Jolie's own tests: JVM and browser",
        "",
        `- date: ${new Date().toISOString()}`,
        ...env.map(e => `- ${e}`),
        "",
        "| unit | JVM | browser | notes |",
        "|---|---|---|---|",
        ...results.map(r => {
            const notes = [r.jvm && r.jvm.detail ? "JVM: " + r.jvm.detail : "", r.browser && r.browser.detail ? (r.browser.status === "skip" ? "" : "browser: ") + r.browser.detail : ""]
                .filter(Boolean).join("; ").replace(/\|/g, "\\|");
            return `| ${r.unit} | ${cell(r.jvm)} | ${cell(r.browser)} | ${notes} |`;
        }),
        "",
        ...(opts["no-jvm"] ? [] : [`JVM: ${summary("jvm")}`, ""]),
        ...(opts["no-browser"] ? [] : [`Browser: ${summary("browser")}`, ""]),
    ].join("\n");
    fs.writeFileSync(path.join(OUT, "results.md"), md);
    // The full output of every failed unit, for investigation
    const failed = results.flatMap(r => ["jvm", "browser"]
        .filter(s => r[s] && (r[s].status === "fail" || r[s].status === "error"))
        .map(s => `===== ${r.unit} (${s})\n${r[s].output.trimEnd()}\n`));
    fs.writeFileSync(path.join(OUT, "failures.txt"), failed.join("\n"));
    console.log(`report: ${path.relative(process.cwd(), path.join(OUT, "results.md"))}, outputs of failed units: ${path.relative(process.cwd(), path.join(OUT, "failures.txt"))}`);
}

main().catch(e => {
    console.error(e);
    process.exit(1);
});
