// Comparison of program outputs: the JVM output (expected) against the browser output (actual).
//
// Both outputs are first normalised line by line (line endings, trailing spaces, the rules of the
// manifest), then compared in one of three modes:
//
//   lines   the lines must be equal and in the same order;
//   sorted  the lines must be equal, in any order (for outputs of concurrent sessions);
//   tree    the output is read as a tree by indentation: top-level lines must be in the same order,
//           while the indented lines below a line (its children) may come in any order, at every
//           level. Blank lines are ignored. This is the mode for valueToPrettyString: the order of the children of a value
//           depends on the iteration order of a hash map, which differs between the JVM and TeaVM.
//
// When the outputs differ, the result carries a line diff. In tree mode both trees are printed with
// their children sorted first, so that the diff only shows real differences, not reorderings.

"use strict";

/** Applies the normalisation rules: [{ match, flags?, replace }], replace null drops the line. */
function normalize(text, rules = []) {
    const compiled = rules.map(r => ({ re: new RegExp(r.match, r.flags || ""), replace: r.replace }));
    const out = [];
    for (let line of text.replace(/\r\n?/g, "\n").split("\n")) {
        line = line.replace(/\s+$/, "");
        let dropped = false;
        for (const { re, replace } of compiled) {
            if (!re.test(line)) continue;
            if (replace === null || replace === undefined) { dropped = true; break; }
            line = line.replace(re, replace);
        }
        if (!dropped) out.push(line);
    }
    while (out.length && out[out.length - 1] === "") out.pop();
    while (out.length && out[0] === "") out.shift();
    return out;
}

/*
 * The characters that can make up the indentation of a line: whitespace, and the box-drawing
 * characters valueToPrettyString draws its trees with ("├─── ", "│    ", "╰─── ", also "└"). They
 * all count as indentation: which of them a line has depends on the order of its siblings (the last
 * child gets "╰" and no "│" below it), which is exactly what tree mode must ignore.
 */
const INDENT = /^[\t │├╰└─]+/;

/** Reads lines as a forest by indentation (the column where the text starts). */
function parseTree(lines) {
    const root = { text: null, indent: -1, children: [] };
    const stack = [root];
    for (const line of lines) {
        const indent = line.length - line.replace(INDENT, "").length;
        const node = { text: line.replace(INDENT, "").trim(), indent, children: [] };
        /*
         * Blank lines are ignored: valueToPrettyString ends a tree with one, which would otherwise be
         * attached to whichever node happens to be printed last, and so depend on the order of
         * children.
         */
        if (node.text === "") continue;
        while (stack[stack.length - 1].indent >= node.indent) stack.pop();
        stack[stack.length - 1].children.push(node);
        stack.push(node);
    }
    return root.children;
}

/** A canonical key of a subtree: equal keys mean equal subtrees, up to the order of children. */
function key(node) {
    if (node.key === undefined) {
        node.key = JSON.stringify([node.text, node.children.map(key).sort()]);
    }
    return node.key;
}

/** Prints a forest with every level of children sorted by key (top level kept in order). */
function printSorted(forest, depth = 0, out = []) {
    for (const node of forest) {
        out.push("  ".repeat(depth) + node.text);
        const children = [...node.children].sort((a, b) => (key(a) < key(b) ? -1 : key(a) > key(b) ? 1 : 0));
        printSorted(children, depth + 1, out);
    }
    return out;
}

/** Line diff (longest common subsequence). Returns lines prefixed with "  ", "- " (expected) or "+ " (actual). */
function diff(a, b, context = 3) {
    const n = a.length, m = b.length;
    if (n * m > 4_000_000) {
        // too large for the table: report the first difference only
        let i = 0;
        while (i < n && i < m && a[i] === b[i]) i++;
        return [`(outputs too long for a full diff; first difference at line ${i + 1})`,
            "- " + (a[i] ?? "<end>"), "+ " + (b[i] ?? "<end>")];
    }
    const lcs = Array.from({ length: n + 1 }, () => new Uint32Array(m + 1));
    for (let i = n - 1; i >= 0; i--) {
        for (let j = m - 1; j >= 0; j--) {
            lcs[i][j] = a[i] === b[j] ? lcs[i + 1][j + 1] + 1 : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
        }
    }
    const ops = [];
    let i = 0, j = 0;
    while (i < n || j < m) {
        if (i < n && j < m && a[i] === b[j]) { ops.push("  " + a[i]); i++; j++; }
        else if (i < n && (j === m || lcs[i + 1][j] >= lcs[i][j + 1])) { ops.push("- " + a[i]); i++; }
        else { ops.push("+ " + b[j]); j++; }
    }
    // keep only the changes and a few lines of context around them
    const keep = new Array(ops.length).fill(false);
    ops.forEach((op, k) => {
        if (op[0] !== " ") for (let c = Math.max(0, k - context); c <= Math.min(ops.length - 1, k + context); c++) keep[c] = true;
    });
    const out = [];
    let skipped = false;
    ops.forEach((op, k) => {
        if (keep[k]) { out.push(op); skipped = false; }
        else if (!skipped) { out.push("  ..."); skipped = true; }
    });
    return out;
}

/**
 * Compares two outputs.
 *
 * @param {string} expected the JVM output
 * @param {string} actual the browser output
 * @param {{ mode?: string, rules?: object[] }} options
 * @returns {{ equal: boolean, diff: string[] }}
 */
function compare(expected, actual, { mode = "tree", rules = [] } = {}) {
    let a = normalize(expected, rules), b = normalize(actual, rules);
    let equal;
    switch (mode) {
        case "lines":
            equal = a.length === b.length && a.every((l, k) => l === b[k]);
            break;
        case "sorted":
            a = [...a].sort(); b = [...b].sort();
            equal = a.length === b.length && a.every((l, k) => l === b[k]);
            break;
        case "tree": {
            const ta = parseTree(a), tb = parseTree(b);
            equal = ta.length === tb.length && ta.every((t, k) => key(t) === key(tb[k]));
            if (!equal) { a = printSorted(ta); b = printSorted(tb); }
            break;
        }
        default:
            throw new Error("unknown comparison mode: " + mode);
    }
    return { equal, diff: equal ? [] : diff(a, b) };
}

/**
 * Splits the text a browser worker printed into the streams of a JVM process. The worker sends one
 * text channel: System.err lines carry "[err] ", Jolie's logger and JavaScript errors arrive through
 * console.* as "[error] ", "[warn] ", "[info] ", "[log] ", "[debug] ", and JolieJS ends a program
 * with "[<name> finished]". Everything else is standard output.
 */
function splitBrowserOutput(text, name) {
    const streams = { stdout: [], stderr: [], log: [] };
    const finished = `[${name} finished]`;
    for (const line of text.replace(/\r\n?/g, "\n").split("\n")) {
        if (line === finished) continue;
        if (line.startsWith("[err] ")) streams.stderr.push(line.substring(6));
        else if (/^\[(error|warn|info|log|debug)\] /.test(line)) streams.log.push(line);
        else streams.stdout.push(line);
    }
    return { stdout: streams.stdout.join("\n"), stderr: streams.stderr.join("\n"), log: streams.log.join("\n") };
}

module.exports = { normalize, parseTree, compare, diff, splitBrowserOutput };
