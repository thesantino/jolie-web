/*
 * Copyright (C) 2026 Santino Paja
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301  USA
 */

/*
 * Processes: programs started by other programs, with the jolie command (Exec service, through
 * ProcessBuilder; see jolie.compat.proc). Each process is a Web Worker like any other program, but
 * without a card on the page: its standard streams and its exit code go to the program that started
 * it, over a MessageChannel that worker.js creates and the page hands over to the new worker.
 *
 * The page creates the worker, not the parent worker, so that the process is joined to the page's
 * virtual network and sees the persistent files like every other program. The same code serves the
 * page (index.html) and the test harness, each with its own router.
 *
 * A process ends when its program ends, when the program that started it destroys it, or when that
 * program is stopped: unlike operating system processes, processes do not outlive their parent.
 *
 * Messages from a worker (handled by handle()):
 *   spawn { id, args, dir, port }   start a process; port is the parent's end of its channel
 *   kill { id }                     terminate a process
 * Messages to the parent worker:
 *   procEnded { id, code, error }   the process was terminated, or its worker failed
 * Messages to the process worker:
 *   exec { name, args, dir, port, node, relay }   run the jolie command
 */

/**
 * @param {object} options
 * @param {function(Worker, object): boolean} options.route  the page's virtual network router
 * @param {function(Worker): void} options.forget  releases a worker's ports and connections
 * @param {function(): object} options.network  the node name and relay for new workers ({ node, relay })
 * @param {function(): string} options.workerUrl  the URL of worker.js
 * @param {function(Worker, string): void} [options.log]  receives the steps of each process, for
 *        diagnostics, with the parent worker
 * @returns {{ handle: function(Worker, object): boolean, killAll: function(Worker): void }}
 */
export function createProcesses({ route, forget, network, workerUrl, log = () => {} }) {
    const byParent = new Map();     // parent worker -> Map(id -> process worker)
    let count = 0;

    function children(parent) {
        let c = byParent.get(parent);
        if (!c) byParent.set(parent, c = new Map());
        return c;
    }

    /** Handles a message of a worker, if it is about processes; returns true if it was. */
    function handle(w, d) {
        switch (d.type) {
            case "spawn":
                spawn(w, d);
                return true;
            case "kill":
                if (release(w, d.id)) w.postMessage({ type: "procEnded", id: d.id, code: 143 });
                return true;
        }
        return false;
    }

    function spawn(parent, d) {
        const name = "process-" + (++count);
        const child = new Worker(workerUrl(), { type: "module" });
        children(parent).set(d.id, child);
        log(parent, `${name}: spawn ${JSON.stringify(d.args.split("\0"))} in ${d.dir}`);
        child.onmessage = e => {
            const m = e.data;
            if (route(child, m)) return;
            if (handle(child, m)) return;      // a process can start processes too
            switch (m.type) {
                case "ready":
                    log(parent, `${name}: loaded`);
                    // A process gives stack traces if its parent does (see worker.js)
                    child.postMessage({ type: "exec", name, args: d.args, dir: d.dir, port: d.port, stackTraces: d.stackTraces, ...network() }, [d.port]);
                    break;
                case "started":
                    log(parent, `${name}: started`);
                    break;
                case "exited":
                    // The exit code has already gone to the parent, over the channel
                    log(parent, `${name}: exited`);
                    release(parent, d.id);
                    break;
                case "out":
                    // A process sends its output to its parent; anything here is a problem of its worker
                    log(parent, `${name}: ${m.text.trimEnd()}`);
                    break;
            }
        };
        child.onerror = e => {
            log(parent, `${name}: worker error: ${e.message}`);
            if (release(parent, d.id)) {
                parent.postMessage({ type: "procEnded", id: d.id, code: 1, error: "[worker error] " + e.message });
            }
        };
    }

    /* Terminates a process and its own processes; returns false if it had already ended. */
    function release(parent, id) {
        const c = byParent.get(parent);
        const child = c?.get(id);
        if (!child) return false;
        c.delete(id);
        killAll(child);
        forget(child);
        child.terminate();
        return true;
    }

    /** Terminates every process started by a worker, e.g. when its program is stopped. */
    function killAll(w) {
        const c = byParent.get(w);
        if (!c) return;
        for (const id of [...c.keys()]) release(w, id);
        byParent.delete(w);
    }

    return { handle, killAll };
}
