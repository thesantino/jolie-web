# jolie-browser

Runs the [Jolie](https://www.jolie-lang.org) interpreter (1.13) in the browser. The interpreter, its
standard library and its protocols are compiled **unmodified** to JavaScript with TeaVM 0.16; everything
the browser lacks is supplied by this module, at compile time or as a replacement for missing JDK classes.

Each Jolie program runs in its own Web Worker. Programs talk over `socket://` locations, on the same page,
across machines through a small relay, and with Jolie on the JVM through the relay's TCP bridge.

## Requirements

- JDK 21, Maven 3.9+
- Node.js 18+ (for the relay, the tests and the benchmarks)
- A Chromium-based browser (tested with Chromium 159). Firefox should work, since it supports module
  workers and the Origin Private File System, but it has not been tested; Safari limits persistent files.

## Build

From the root of the Jolie repository:

    mvn install -DskipTests -pl "!test"                                  # once: the upstream modules into ~/.m2
    mvn -f jolie-browser/pom.xml -DskipTests process-classes             # development build
    mvn -f jolie-browser/pom.xml -DskipTests -Prelease process-classes   # release build

The runnable page is assembled in `jolie-browser/target/teavm-js/`: `classes.js` (TeaVM output),
`index.html`, `worker.js`, `fastTimeout.js`, the standard library's `.iol` files and `packages/`.

The development build is readable JavaScript with debug information and source maps, for the browser's
DevTools (about 22 MB). The release build is obfuscated and without debug information: about 6.0 MB
(5900 KiB), 0.74 MB (727 KiB) compressed with brotli. Both pass the same tests. The TeaVM settings are
properties at the top of `pom.xml` and can be overridden on the command line, e.g.
`-Dbrowser.optimizationLevel=ADVANCED`.

## Run

    cd jolie-browser/relay
    npm install                                       # once
    node relay.js --web ../target/teavm-js

Open `http://localhost:8090/`. Each card is a program: edit, Start, Stop, type into its standard input.
For other machines, the TCP bridge and the configuration file (`relay.config.json`), see
[relay/README.md](relay/README.md).

Any static web server works too (then programs reach only the same page):
`npx http-server target/teavm-js` or `python -m http.server -d target/teavm-js`.

During development the page loads `worker.js?v=<time>` and `classes.js?v=<time>`, so a new build is always
picked up. For a deployment, replace `Date.now()` in `index.html` with a build number.

## Tests and benchmarks

In `tests/` (see [tests/README.md](tests/README.md)), after `npm install` and
`npx playwright install chromium`:

    npm run record     # runs every test program with Jolie on the JVM, stores the output in expected/
    npm test           # runs the 13 targeted tests in headless Chromium, compares with the JVM
    npm run upstream   # runs Jolie's official 97-unit test suite (62 of 69 browser-runnable units pass)
    npm run bench      # runs the benchmark programs on the JVM and in the browser, with a summary table

The 13 targeted tests cover the standard library services, files and persistence, standard input, sodep
and http between programs, MetaJolie, Inspector and Exec. Outputs are compared as trees where Jolie prints
values, so that a different order of children (hash map iteration) is not a difference.

The relay has its own end-to-end check: `npm test` in `relay/`.

## Performance

Measured on the release build with `npm run bench -- --runs 10` (Chromium 159 against Jolie 1.13.4 on
JDK 21, same machine):

| | browser / JVM |
|---|---|
| startup to first output | about 1.2x (0.48 s against 0.42 s) |
| sodep, embedded services, Java service calls | 1.2–1.7x (1.6x sodep warmed, 5000 requests) |
| JSON, value trees, http | 1.9–2.2x |
| interpreter arithmetic loop | 3.2x cold / 8.6x warmed (1M iterations) |
| files | 0.6–1.0x (in memory; OPFS persistence runs asynchronously) |
| string concatenation | about 15.3x (5000 single-character appends) |

## How it works

| Layer | Where | What it does |
|---|---|---|
| Entry points | `jolie.JolieJS` | JavaScript API used by `worker.js`: start/stop programs, stdin, files, network bridge, diagnostics |
| JDK shims | `org.teavm.classlib.java.*` | JDK classes TeaVM lacks: executors, locks, `CompletableFuture`, `Semaphore`, `MessageDigest` (MD5), `LineNumberReader`, `StringJoiner`, ... |
| Call rewrites | `jolie.compat.JolieCompatPlugin` | a TeaVM `ClassHolderTransformer`: a table of rules redirecting calls TeaVM cannot compile or that make no sense in a worker (class loaders, resources, scheduler, `System.console`, stdin chain, charset quirks, ...) to `jolie.compat.*` |
| Package substitution | `jolie.compat.BrowserSubstitutionPolicy`, `jolie.compat.shim.*` | maps `javax.xml`, `org.w3c.dom`, `org.xml.sax` onto stubs (XML is not supported; creating parsers works, using them fails clearly) and `jolie.cli` onto a browser `CommandLineParser` |
| Reflection, resources | `JolieReflectionSupplier`, `JolieResourceSupplier` | Java services callable by reflection; data files embedded in the JS (http charset table, MIME types) |
| Services and protocols | `jolie.compat.JavaServices`, `Protocols`, `Embedding` | registry of the upstream Java services and protocols compiled in; legacy Jolie embedding through upstream's extension |
| File system | `jolie.compat.fs.HttpFileSystem` | TeaVM's virtual file system: in memory; missing files (the standard library, modules) fetched from the web server with a synchronous request in the worker; program changes copied to the browser's Origin Private File System; `file:` URL handler |
| Output, input | `jolie.compat.io` | `System.out/err` to the page, standard input from the page |
| Network | `jolie.compat.net`, `jolie.net.Browser*` | `socket://` over byte pipes (plus `local` and `auto` media): same page through the page's router (MessageChannel), other machines and TCP hosts through the relay (WebSocket) |
| Page | `web/` | program cards, network view, stored files, the router between workers, child workers for `Exec` |
| Relay | `relay/` | Node.js: node directory, connection pairing, TCP bridge, serves the page |
| Tests | `tests/` | targeted tests, upstream Jolie suite driver, benchmark programs, JVM recordings, runners (Playwright) |

## Supported

- Language: parser, semantic verifier, module system (`from ... import`, `/packages`), legacy `include`
- Execution: concurrency, `spawn`, parallel branches, single/concurrent/sequential services, faults/scopes, correlation sets, correct shutdown
- Embedding: Java services, internal services, Jolie files (legacy `embedded { Jolie: ... }`)
- Protocols and media: `sodep`, `http` (json and other non-XML formats), over `socket://`, plus `local` and `auto` media
- Services (upstream, unmodified): Console (incl. input), Time (incl. timeouts, local time zone), StringUtils,
  Math, JsonUtils, Runtime, Converter, HTMLUtils, MessageDigest, QueueUtils, SemaphoreUtils, SecurityUtils,
  UriTemplates, ZipUtils, Values, Vectors, Reflection, File, IniUtils, MetaJolie, Inspector, Exec (`jolie` in child Web Workers)

## Not supported (and why)

| Feature | Reason |
|---|---|
| XML (format `xml`, SOAP, XML-RPC, XmlUtils, WebServicesUtils, `writeFile` as XML) | no XML engine in TeaVM's class library |
| Arbitrary OS commands in `Exec`, Database (JDBC), SMTP, XMPP, Network, Unix sockets, Swing UI, Bluetooth | browser sandbox forbids external OS processes, JDBC drivers, raw/Unix sockets and desktop UI (`Exec` only launches `jolie` in child Web Workers) |
| Scheduler, Mustache, JS embedding | their libraries / engines (Quartz, mustache.java, JVM script engine) are not ported |
| `validateJson` (JsonUtils), `stats` (Runtime) | removed at compile time: JSON Schema validation is built on Jackson (reflection), and the statistics read the JVM's management API |
| Message digests other than MD5 | the only algorithm the upstream services use; others fail as an unknown algorithm does on the JVM |
| Compiled programs (`.olc`), JAP archives, HTTP `include` URLs | `.olc` uses Java serialisation; JAP needs zip filesystems; HTTP `include` fetches outside the virtual network |
| Real TCP from the browser | browsers cannot open sockets: only through the relay's TCP bridge |
| TLS between machines | needs certificates; the relay and page use plain http/ws |

Known differences from the JVM:
- files written by a program are visible to other programs started later (a snapshot at program start);
  with concurrent writers, the last one wins
- modification times and read-only flags of files are not persisted
- the time zone is detected by offset (e.g. `Europe/Belgrade` for Rome: same rules, different ID)
- `valueToPrettyString` may list a node's children in a different order (hash map iteration)
- a file with several services runs the service `Main`; on the JVM, `jolie` needs `--service Main`
- `readLine` works with input from the page; on the JVM, `System.console()` needs a real terminal
- persistent files need a secure origin (https or localhost)
