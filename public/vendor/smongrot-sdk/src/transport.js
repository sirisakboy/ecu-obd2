// Transport contract + a small receive queue the adapters share.
//
// A Transport moves raw bytes on the K-Line cable. Required:
//   write(bytes: Uint8Array): Promise<void>
//   read(timeoutMs: number): Promise<Uint8Array|null>   next received chunk, or
//                                                       null if none arrives in time
// Optional:
//   flush(): Promise<void>        drop bytes received so far (called before each request)
//   wake(lowMs): Promise<void>    ATOMIC wake pulse timed on the adapter (preferred)
//   setBreak(on): Promise<void>   drive the line LOW (break) / release it (fallback wake)
//   close(): Promise<void>
// The line must already be 10400 baud 8N1 (kline.physical).

/** FIFO of received chunks with a timed read. */
export class ChunkQueue {
  constructor() { this.chunks = []; this.waiter = null; this.closed = false; }
  push(chunk) {
    if (!chunk || chunk.length === 0) return;
    const c = Uint8Array.from(chunk);
    if (this.waiter) { const w = this.waiter; this.waiter = null; clearTimeout(w.timer); w.resolve(c); }
    else this.chunks.push(c);
  }
  clear() { this.chunks.length = 0; }
  close() { this.closed = true; if (this.waiter) { clearTimeout(this.waiter.timer); this.waiter.resolve(null); this.waiter = null; } }
  read(timeoutMs) {
    if (this.chunks.length) return Promise.resolve(this.chunks.shift());
    if (this.closed || timeoutMs <= 0) return Promise.resolve(null);
    return new Promise((resolve) => {
      const timer = setTimeout(() => { this.waiter = null; resolve(null); }, timeoutMs);
      this.waiter = { resolve, timer };
    });
  }
}

export class SmongrotError extends Error {
  /** @param {string} code @param {string} message */
  constructor(code, message) { super(message); this.name = 'SmongrotError'; this.code = code; }
}
