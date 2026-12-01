// Self-test of the comparison: npm run selftest

"use strict";

const test = require("node:test");
const assert = require("node:assert");
const { compare, normalize, splitBrowserOutput } = require("./compare");

const JVM = [
    "=== getMetaData",
    "Value:",
    "\t.service[0]",
    "\t\t.name[0] = Calc",
    "\t\t.input[0] = In",
    "\t.types[0]",
    "\t\t.name[0] = Req",
    "\t\t.fields[0] = x",
    "\t\t.fields[1] = tag",
    "done",
].join("\r\n") + "\r\n";

// same value, children of service and the top-level entries in another order
const BROWSER = [
    "=== getMetaData",
    "Value:",
    "\t.types[0]",
    "\t\t.fields[0] = x",
    "\t\t.fields[1] = tag",
    "\t\t.name[0] = Req",
    "\t.service[0]",
    "\t\t.input[0] = In",
    "\t\t.name[0] = Calc",
    "done",
    "",
].join("\n");

test("tree mode ignores the order of children", () => {
    assert.strictEqual(compare(JVM, BROWSER).equal, true);
});

test("lines mode does not", () => {
    assert.strictEqual(compare(JVM, BROWSER, { mode: "lines" }).equal, false);
});

test("tree mode keeps the order of top-level lines", () => {
    assert.strictEqual(compare("a\nb\n", "b\na\n").equal, false);
});

test("a changed value is reported, without the reorderings", () => {
    const r = compare(JVM, BROWSER.replace("= Calc", "= Calk"));
    assert.strictEqual(r.equal, false);
    const changes = r.diff.filter(l => l.startsWith("- ") || l.startsWith("+ "));
    assert.deepStrictEqual(changes.map(l => l.replace(/\s+/g, " ")), ["- .name[0] = Calc", "+ .name[0] = Calk"]);
});

test("a value moved to another parent is a difference", () => {
    const moved = BROWSER.replace("\t\t.input[0] = In\n", "").replace("\t\t.name[0] = Req\n", "\t\t.name[0] = Req\n\t\t.input[0] = In\n");
    assert.strictEqual(compare(JVM, moved).equal, false);
});

test("sorted mode ignores line order", () => {
    assert.strictEqual(compare("c0\nc1\nc2", "c2\nc0\nc1", { mode: "sorted" }).equal, true);
});

test("normalisation rules replace and drop lines", () => {
    const rules = [{ match: "\\d+ ms", replace: "<t> ms" }, { match: "^DEBUG", replace: null }];
    assert.deepStrictEqual(normalize("took 12 ms\nDEBUG x\nend\n\n", rules), ["took <t> ms", "end"]);
    assert.strictEqual(compare("took 12 ms", "took 3 ms", { rules }).equal, true);
});

test("the browser output is split into streams", () => {
    const raw = "hello\n[err] oops\n[info] [main.ol] log line\nworld\n\n[main finished]\n";
    const s = splitBrowserOutput(raw, "main");
    assert.strictEqual(s.stdout.trim(), "hello\nworld");
    assert.strictEqual(s.stderr, "oops");
    assert.strictEqual(s.log, "[info] [main.ol] log line");
    assert.strictEqual(compare("hello\nworld\n", s.stdout).equal, true);
});

// the drawn trees of valueToPrettyString in Jolie 1.13: the "├" / "╰" / "│" characters depend on order
const DRAWN_JVM = [
    "=== getMetaData",
    "root",
    "├─── types",
    "│    ├─── name:string = \"Req\"",
    "│    ╰─── documentation:string = \"\"",
    "╰─── service",
    "     ╰─── name:string = \"Calc\"",
].join("\n");
const DRAWN_BROWSER = [
    "=== getMetaData",
    "root",
    "├─── service",
    "│    ╰─── name:string = \"Calc\"",
    "╰─── types",
    "     ├─── documentation:string = \"\"",
    "     ╰─── name:string = \"Req\"",
].join("\n");

test("tree mode reads the drawn trees of valueToPrettyString", () => {
    assert.strictEqual(compare(DRAWN_JVM, DRAWN_BROWSER).equal, true);
    assert.strictEqual(compare(DRAWN_JVM, DRAWN_BROWSER.replace("Calc", "Calk")).equal, false);
});

test("a drawn child moved to another parent is a difference", () => {
    const moved = DRAWN_BROWSER.replace("│    ╰─── name:string = \"Calc\"\n", "").replace("╰─── types", "├─── types\n│    ╰─── name:string = \"Calc\"\n╰─── x");
    assert.strictEqual(compare(DRAWN_JVM, moved).equal, false);
});

test("tree mode ignores blank lines, wherever the order puts them", () => {
    assert.strictEqual(compare(DRAWN_JVM + "\n\n=== next", DRAWN_BROWSER + "\n=== next").equal, true);
});
