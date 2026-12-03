# Jolie browser relay

Connects Jolie programs running in browsers on different machines, and bridges them to real TCP hosts
(e.g. Jolie on the JVM). It can also serve the page, so every machine needs just one address.

## Quick start

Build the page first (from the repository root: `mvn -f jolie-browser/pom.xml -DskipTests process-classes`,
add `-Prelease` for the smaller, obfuscated build). It is assembled in `jolie-browser/target/teavm-js`.
Then, in this folder:

    npm install
    node relay.js --web ../target/teavm-js

On every machine, open `http://<relay machine>:8090/` and give the page a node name (e.g. `alice`).
The page finds the relay by itself, and shows which nodes are online and which ports they listen on.

On the relay machine itself, prefer `http://localhost:8090/`: browsers only give persistent file storage
to secure origins (https or localhost). Elsewhere, programs and networking work normally, but files are
kept in memory only.

## Addressing (output port locations in browser programs)

| location | goes to |
|---|---|
| `socket://localhost:P`, `socket://<own node>:P` | a program on the same page |
| `socket://<node>:P` | the program listening on port P in the browser named `<node>` |
| `socket://<host>:P` (not a node) | a real TCP connection made by the relay machine, if allowed (`--allow`); so `127.0.0.1` means the relay's own machine |

Input ports always listen on their own page (keep `socket://localhost:P`); with a relay they are also
reachable as `<node>:P`.

## Options

| option | meaning |
|---|---|
| `--port <n>` | port for the page and the WebSocket (default 8090) |
| `--web <folder>` | serve the page from this folder (the build output, `../target/teavm-js`) |
| `--allow <host:port>` | let browser programs connect to this real TCP target (repeatable; `host:*` = any port) |
| `--expose <tcp>=<node>:<port>` | open real TCP port `<tcp>` leading to browser listener `<node>:<port>`, so JVM clients can call browser services (repeatable) |
| `--config <file>` | read the same settings from JSON (default `relay.config.json` if present): `{ "port", "web", "allowTcp": [...], "expose": [{ "tcpPort", "node", "port" }] }` |

Rules from the configuration file and from the command line are combined; a rule given in both counts
once.

Example: browser programs may call a JVM service on the relay machine's port 8000, and JVM clients reach
the browser service `alice:8000` at port 9000:

    node relay.js --web ../target/teavm-js --allow 127.0.0.1:8000 --expose 9000=alice:8000

## Without --web

The page can still be served by any static server; then enter the relay address (`ws://<relay machine>:8090`)
in the page's Relay field.

## Testing

    npm test

Starts the relay on free ports, with WebSocket clients in place of browser workers and a small TCP echo
server in place of a JVM program, and checks connections between nodes in both directions, the TCP
bridge (`--allow`) and exposed ports (`--expose`), cleanup when a worker leaves, that only the two ends
of a connection can use it, and that malformed input does not stop the relay.

## Security and limits

The relay forwards anything to anyone who can reach its port, and serves the `--web` folder to anyone.
Use it on a trusted network, and keep `--allow` minimal. Within those limits:

- a connection can only be used and closed by its two ends;
- a port is registered under the node name a worker gives, without any check that the name is its own:
  whoever registers a port first owns it;
- a malformed message or request is rejected without affecting other clients.

Data is forwarded as it arrives, without flow control: when one side sends faster than the other
receives, the relay buffers the difference in memory.
