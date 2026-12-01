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
 * Zero-delay timeouts without the browser's minimum delay. worker.js imports this before the
 * compiled interpreter.
 *
 * TeaVM switches between its threads (coroutines) by scheduling the next one with
 * setTimeout( f, 0 ). The HTML standard lets browsers clamp nested timeouts to at least 4 ms, and in
 * a concurrent program thread switches are nested almost always, so every wait and wake-up would
 * cost 4 ms or more. Here, zero-delay timeouts are delivered as messages on a MessageChannel
 * instead, which the browser delivers without a minimum delay. Timeouts with a real delay still use
 * the browser's timers.
 */

const nativeSetTimeout = self.setTimeout.bind(self);
const nativeClearTimeout = self.clearTimeout.bind(self);

const queue = new Map();   // id -> callback, for the zero-delay timeouts not run yet
let nextId = 1;
const ch = new MessageChannel();
ch.port1.onmessage = e => {
    const fn = queue.get(e.data);
    if (fn) {
        queue.delete(e.data);
        fn();
    }
};

self.setTimeout = (fn, delay, ...args) => {
    if (!delay || delay <= 0) {
        // Negative ids cannot collide with the browser's, which are positive
        const id = -(nextId++);
        queue.set(id, () => fn(...args));
        ch.port2.postMessage(id);
        return id;
    }
    return nativeSetTimeout(fn, delay, ...args);
};

self.clearTimeout = id => {
    if (id < 0) queue.delete(id);
    else nativeClearTimeout(id);
};