# Automated tests: browser build against the JVM

Every test program runs twice: once with the real Jolie interpreter on the JVM, which gives the
reference output, and once in the browser build in headless Chromium. Each program's output in the
browser must match its JVM output.

```
tests/
  tests.json        the list of tests
  cases/            the test programs
  expected/         JVM outputs (recorded, committed)
  actual/           browser outputs of the last run (not committed)
  record-jvm.js     records expected/ with the JVM
  run-browser.js    runs the tests in the browser and compares
  run-upstream.js   runs Jolie's official test suite (../../test)
  bench.json        the list of benchmarks
  bench/            the benchmark programs
  bench.js          runs the benchmarks on both platforms and summarises
  bench-results/    one folder per benchmark run (not committed)
  upstream-results/ results.md and failures.txt from the last upstream run
  harness/          the page the browser runs open (same worker.js and router as index.html)
  lib/              manifest, comparison, static server, JVM and browser launchers
```

## Setup (once)

Node.js 18 or later, and the Jolie command line interface for recording.

```
cd jolie-browser/tests
npm install
npx playwright install chromium
```

## Usage

```
npm run record                                                  # JVM: (re)write expected/ — after adding or changing a test
mvn -f jolie-browser/pom.xml -DskipTests process-classes        # from the repository root (add -Prelease for release build)
npm test                                                        # browser: run all 13 targeted tests and compare
```

Options, after `--` with npm (`npm test -- --only sodep`) or directly with node:

| | |
|---|---|
| `--only a,b` | run only these tests (both scripts) |
| `--jolie <cmd>` | the command that starts Jolie, if it is not `jolie` on the PATH (record) |
| `--keep` | keep the temporary folders the JVM programs ran in (record) |
| `--dist <folder>` | the build to test, default `../target/teavm-js` (test) |
| `--headed` | show the browser window (test) |
| `--verbose` | print every output, also of passing tests (test) |

`npm test` exits with 1 if a test fails, so it can run in CI. `npm run selftest` checks the comparison
itself.

## How outputs are compared

Only standard output is compared by default. The browser's single output channel is split back into
streams first: `[err] ` lines are standard error, `[info] `/`[warn] `/... lines are Jolie's logger
(which on the JVM goes to standard error in a different format), and `[<name> finished]` is dropped.

Then both outputs are normalised (line endings, trailing spaces, the `normalize` rules) and compared
in the test's `compare` mode:

- `tree` (default): the output is read as a tree by indentation. Top-level lines must come in the same
  order, but the indented lines under a line may come in any order, at every level. This is what
  `valueToPrettyString` needs: the order of a value's children depends on hash map iteration, which
  differs between the JVM and TeaVM (seen with MetaJolie and Inspector). On a failure, both trees are
  printed with sorted children, so the diff shows only real differences.
- `lines`: same lines in the same order.
- `sorted`: same lines in any order (e.g. outputs of concurrent sessions).

## Adding a test

Put the program(s) in `cases/` and add an entry to `tests.json`:

```json
{
    "name": "sodep",
    "programs": [
        { "file": "cases/sodep/sodep_server.ol", "background": true, "port": 8090 },
        { "file": "cases/sodep/sodep_client.ol" }
    ]
}
```

Programs run in order, in one shared working directory (a temporary folder on the JVM, an emptied
persistent folder in the browser). A program must end before the next one starts, unless it is
`background`: then the next one starts as soon as it listens on `port` (or after `delay` ms; with
both, `delay` ms after it listens), and it is stopped when the test ends.

Other fields: `stdin` (text written to standard input, which is then closed), `jvmArgs` (options for
the `jolie` command, e.g. `["--service", "Main"]` for a file with several services), `jvmFile` (another program to run in its place
on the JVM), `files` (extra files
placed in the working directory, e.g. a module the program imports), `compare`, `streams`
(`["stdout", "stderr"]`), `normalize` (`[{ "match": "\\d+ ms", "replace": "<t> ms" }]`, `null`
drops the line), `timeout` (ms), `record: false` (the expected output is written by hand).

Then run `npm run record -- --only <name>` and check the recorded output before committing it.

## Benchmarks

```
npm run bench                      # 5 runs per benchmark and platform, after 1 warm-up run
npm run bench -- --runs 10 --only startup,compute,services,files,embedded,sodep,http
npm run bench -- --runs 5 --only compute-long,sodep-long,sodep-relay-long
npm run bench -- --no-jvm          # browser only (also --no-browser)
```

Every run is cold: a new JVM process, or a new browser context with new workers. Three kinds of
numbers are collected:

- **startup** (benchmark `startup`): from starting the process or creating the worker to the first
  output and to the end of the smallest program; in the browser also until the compiled module is
  loaded.
- **in-program times**: the benchmark programs time their own work with `getCurrentTimeMillis` and
  print `BENCH <name> <ms>`, so both platforms measure exactly the same work. They also print
  `CHECK <name> <value>`, which must agree between the platforms; a difference is reported.
- **size** of `classes.js`, raw and compressed with gzip and brotli, as a web server would send it.

| benchmark | what it measures |
|---|---|
| `startup` | the smallest program, measured from the outside |
| `compute` | arithmetic in a loop, string building, value trees (build, deep copy, traverse) |
| `compute-long` | arithmetic in one process: 100k first, 400k unmeasured warm-up, then 1M timed |
| `services` | 5000 calls to a Java service, JSON conversion both ways |
| `files` | writing, reading and deleting 200 small files |
| `embedded` | 2000 calls to a Jolie service embedded through a local port |
| `sodep` | 500 round trips over sodep (virtual network in the browser, TCP on the JVM) |
| `sodep-long` | sodep in one process: 500 first, 1500 unmeasured warm-up, then 5000 timed |
| `sodep-relay` | the `sodep` round trips through the relay (browser); the same client over TCP on the JVM |
| `sodep-relay-long` | the phases of `sodep-long` through the relay (browser); TCP on the JVM |
| `http` | 200 round trips over http/json |
| `http-relay` | the `http` round trips through the relay (browser); the same client over TCP on the JVM |

The `-relay` benchmarks (marked `"relay": true` in `bench.json`) run the server and the client as two
nodes, `server` and `client`, each worker with its own WebSocket to the relay, so every message goes
worker → relay → worker, all on this machine. `bench.js` starts the relay itself (`../relay/relay.js`,
on a free port, without a configuration file); it needs `npm install` in `../relay`, otherwise these
benchmarks fail in the browser with "no relay". Compared with `sodep` and `http`, they show what the
relay adds to a round trip.

The results are printed and saved in `bench-results/<date-time>/`: `summary.md` (the table, with the
machine, the versions and the build size) and `raw.csv` (every run, for charts). The table gives the
median of the runs with minimum and maximum, and the browser / JVM ratio of the medians.

For numbers to publish: build with `-Prelease` (obfuscated production build), close other programs,
plug in the laptop, and use enough runs (`--runs 10` for short runs, `--runs 5` for `-long` runs)
that the minimum and maximum are close to the median.

## Jolie's own tests

`run-upstream.js` (also `npm run upstream`) runs the tests that come with the interpreter, in the `test`
folder of the Jolie repository (by default `../../test`, next to `jolie-browser`), on the JVM and in the
browser:

```
npm run upstream                                # all 97 units, on both platforms
npm run upstream -- --only for,spawn            # some units ("primitives/for.ol" or just "for")
npm run upstream -- --no-jvm                    # browser only (also --no-browser)
```

Each unit is a service with a `test` operation that checks its own results: it passes if the call
returns, and fails with a fault otherwise, so no recorded output is needed. The script runs one unit
at a time with a small driver, the equivalent of Jolie's `test.ol` for a single unit, unchanged on
both platforms: on the JVM in the test folder, as Jolie's build does; in the browser as a program of
the harness, with the test folder served at `/` next to the build, so that units find their files at
the same relative paths. Units that need what the browser cannot offer (XML, JDBC, JavaScript
embedding, local sockets...) are listed in `SKIP` with the reason, and run only on the JVM.

Results are printed and written to `upstream-results/results.md`; the full output of every failed
unit goes to `upstream-results/failures.txt`.
