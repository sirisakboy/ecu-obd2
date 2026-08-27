// Honda K-line (eculib port) protocol tests against the virtual Honda bike ECU.
// Run: node test/honda.test.mjs
import assert from 'node:assert/strict';

import { HondaECU, ECUSTATE, HONDA_DTC, checksum8bitHonda, formatMessage } from '../public/js/honda/kline.js';
import { createKlineSimulator } from '../public/js/transport/klineSimulator.js';

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let passed = 0;

function ok(name, fn) {
  return Promise.resolve()
    .then(fn)
    .then(() => {
      passed++;
      console.log(`  ✓ ${name}`);
    })
    .catch((e) => {
      console.error(`  ✗ ${name}\n    ${e.message}`);
      process.exitCode = 1;
      throw e;
    });
}

console.log('Honda K-line protocol tests (eculib port)\n');

// --- checksum / framing ------------------------------------------------------
await ok('checksum8bitHonda: two’s complement of sum', () => {
  // sum = 0xE9 → (0xE9 ^ 0xFF) + 1 = 0x17
  assert.equal(checksum8bitHonda([0x72, 0x02, 0x74, 0x01]), 0x17);
  assert.equal(checksum8bitHonda([0x00, 0x01]), 0xff);
  assert.equal(checksum8bitHonda([]), 0x00);
  // any message must hash to 0 when the checksum byte is included
  const { msg } = formatMessage([0x72], [0x74, 0x01]);
  assert.equal(checksum8bitHonda(msg), 0);
});

await ok('formatMessage: layout mtype+len+data+ck, len byte == total', () => {
  const { msg, ml, dl } = formatMessage([0x72], [0x74, 0x01]);
  // 72 | 05 (2+1+2) | 74 01 | 14  — verified by hand
  assert.deepEqual(Array.from(msg), [0x72, 0x05, 0x74, 0x01, 0x14]);
  assert.equal(ml, 1);
  assert.equal(dl, 2);
  assert.equal(msg[ml], msg.length);
  const t3 = formatMessage([0x82, 0x82, 0x00], [0, 0, 0, 8]);
  assert.equal(t3.msg[3], 9); // len = 2 + 3 (mtype) + 4 (data)
});

// --- ECU handshake -----------------------------------------------------------
const sim = createKlineSimulator();
const ecu = new HondaECU(sim, { log: () => {} });

await ok('ping (FE 72) with ignition on', async () => {
  assert.equal(await ecu.ping(), true);
});

await ok('diag (72 00 F0)', async () => {
  assert.equal(await ecu.diag(), true);
});

await ok('detectEcuState → OK when ignition on', async () => {
  assert.equal(await ecu.detectEcuState(), ECUSTATE.OK);
});

await ok('ignition off → no responses, state OFF', async () => {
  sim.setIgnition(false);
  assert.equal(await ecu.ping(), false);
  assert.equal(await ecu.detectEcuState(), ECUSTATE.OFF);
  sim.setIgnition(true);
});

// --- faults -------------------------------------------------------------------
await ok('getFaults: clean ECU reports past fault from sim init', async () => {
  const f = await ecu.getFaults();
  assert.deepEqual(f.current, []);
  assert.deepEqual(f.past, ['01-02']);
});

await ok('inject faults → read back via 74/73 with dictionary', async () => {
  sim.injectFault('19-01');
  sim.injectFault('21-01');
  sim.injectFault('18-01', { past: true });
  const f = await ecu.getFaults();
  assert.deepEqual(f.current.sort(), ['19-01', '21-01']);
  assert.deepEqual(f.past.sort(), ['01-02', '18-01']);
  assert.equal(HONDA_DTC['19-01'], 'CKP sensor no signal');
  sim.clearFaults();
});

await ok('unknown command (no ECU response) → null', async () => {
  // mtype 0x55 is not handled by the ECU → no response → sendCommand returns null.
  const r = await ecu.sendCommand([0x55], [0x01], { retries: 0 });
  assert.equal(r, null);
});

// --- tables -------------------------------------------------------------------
await ok('probeTables: all 12 default tables found', async () => {
  const tables = await ecu.probeTables();
  assert.equal(Object.keys(tables).length, 12);
  for (const [t, [rdl, rdata]] of Object.entries(tables)) {
    assert.ok(rdl > 2, `table ${t} rdl`);
    assert.ok(rdata.length >= 3, `table ${t} data`);
  }
});

// --- flash / recovery handshakes ----------------------------------------------
await ok('initRecover (7b sequence) completes', async () => {
  assert.equal(await ecu.initRecover(), true);
});

await ok('initWrite (7d sequence) completes', async () => {
  assert.equal(await ecu.initWrite(), true);
});

await ok('erase + eraseWait (7e) completes', async () => {
  await ecu.erase();
  assert.equal(await ecu.eraseWait(), true);
});

await ok('postWrite confirms with 0x0f', async () => {
  assert.equal(await ecu.postWrite(), true);
});

await sim.close();
console.log(`\nAll ${passed} Honda K-line tests passed ✓`);
process.exit(process.exitCode || 0);
