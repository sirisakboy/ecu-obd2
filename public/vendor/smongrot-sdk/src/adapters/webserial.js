// WebSerial adapter (Chrome/Edge, https or localhost). The caller gets the port
// from navigator.serial.requestPort() inside a user gesture.
//
// Wake: WebSerial has no atomic pulse, so the fallback setBreak path is used
// (break on, ~70 ms JS timer, break off). Timer jitter can make some ECUs miss
// the wake; connect() retries 4 times (kline.session).
import { ChunkQueue } from '../transport.js';

/** @param {any} port a SerialPort (closed) @returns {Promise<import('../index.js').Transport>} */
export async function openWebSerial(port) {
  await port.open({ baudRate: 10400, dataBits: 8, stopBits: 1, parity: 'none', flowControl: 'none' });
  const q = new ChunkQueue();
  const reader = port.readable.getReader();
  let running = true;
  (async () => {
    try {
      while (running) {
        const { value, done } = await reader.read();
        if (done) break;
        q.push(value);
      }
    } catch { /* port lost */ } finally { q.close(); }
  })();
  const write = async (bytes) => {
    const w = port.writable.getWriter();
    try { await w.write(Uint8Array.from(bytes)); } finally { w.releaseLock(); }
  };
  return {
    write,
    read: (ms) => q.read(ms),
    flush: async () => q.clear(),
    setBreak: (on) => port.setSignals({ break: on }),
    close: async () => { running = false; try { await reader.cancel(); } catch {} reader.releaseLock(); await port.close(); },
  };
}
