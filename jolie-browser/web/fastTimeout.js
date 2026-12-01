const nativeSetTimeout = self.setTimeout.bind(self);
const nativeClearTimeout = self.clearTimeout.bind(self);

const queue = new Map();
let nextId = 1;
const ch = new MessageChannel();
ch.port1.onmessage = (e) => {
    const fn = queue.get(e.data);
    if (fn) { queue.delete(e.data); fn(); }
};

self.setTimeout = (fn, delay, ...args) => {
    if (!delay || delay <= 0) {
        const id = -(nextId++);          // negative ids can't collide with native ones
        queue.set(id, () => fn(...args));
        ch.port2.postMessage(id);
        return id;
    }
    return nativeSetTimeout(fn, delay, ...args);
};

self.clearTimeout = (id) => {
    if (id < 0) queue.delete(id); else nativeClearTimeout(id);
};