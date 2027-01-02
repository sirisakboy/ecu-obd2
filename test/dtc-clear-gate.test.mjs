import assert from 'node:assert/strict';
import { createDtcClearGate, DtcClearGateError, installDtcClearGate } from '../public/js/honda/dtc-clear-gate.js';

const events = [];
let clearCount = 0;
const session = {
  identify: async () => ({ ecmId: 'TEST-ECM' }),
  dtc: { read: async () => ({ outcome: 'faults', codes: [{ label: '7-1' }] }) },
};
const base = {
  session,
  vehicleId: 'SHOP-VEHICLE-01',
  operatorId: 'tech-01',
  stopLive: async () => {},
  assertEngineOff: async () => true,
  clearProcedure: { benchVerified: true, ecmIds: ['TEST-ECM'], clear: async () => { clearCount++; } },
  audit: (event) => events.push(event),
  now: () => '2026-12-17T00:00:00Z',
};

await assert.rejects(
  createDtcClearGate(base).dtc.clear({ confirm: true, reason: 'repair complete', repaired: false }),
  (error) => error instanceof DtcClearGateError && error.code === 'CONFIRMATION_REQUIRED',
);
assert.equal(clearCount, 0);
assert.equal(events.at(-1).result, 'rejected');

const missingLiveStop = createDtcClearGate({ ...base, stopLive: null });
await assert.rejects(
  missingLiveStop.dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' }),
  (error) => error.code === 'LIVE_STOP_REQUIRED',
);
assert.equal(clearCount, 0);

const installTarget = {
  identify: session.identify,
  dtc: { read: session.dtc.read },
};
installDtcClearGate(installTarget, { ...base, session: undefined, clearProcedure: null });
assert.equal((await installTarget.dtc.read()).codes[0].label, '7-1');
await assert.rejects(
  installTarget.dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' }),
  (error) => error.code === 'CLEAR_PROTOCOL_UNVERIFIED',
);

const noProtocol = createDtcClearGate({ ...base, clearProcedure: null });
await assert.rejects(
  noProtocol.dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' }),
  (error) => error.code === 'CLEAR_PROTOCOL_UNVERIFIED',
);
assert.equal(clearCount, 0, 'unknown ECU must never receive a write');

const wrongEcm = createDtcClearGate({
  ...base,
  clearProcedure: { benchVerified: true, ecmIds: ['OTHER-ECM'], clear: async () => { clearCount++; } },
});
await assert.rejects(
  wrongEcm.dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' }),
  (error) => error.code === 'CLEAR_PROTOCOL_UNVERIFIED',
);
assert.equal(clearCount, 0, 'a verified procedure for another ECM must not run');

const auditFailure = createDtcClearGate({ ...base, audit: () => { throw new Error('storage unavailable'); } });
await assert.rejects(
  auditFailure.dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' }),
  (error) => error.code === 'AUDIT_LOG_FAILED',
);
assert.equal(clearCount, 0, 'do not write if the pre-write audit cannot be persisted');

const engineRunning = createDtcClearGate({ ...base, assertEngineOff: async () => false });
await assert.rejects(
  engineRunning.dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' }),
  (error) => error.code === 'ENGINE_NOT_CONFIRMED_OFF',
);
assert.equal(clearCount, 0);

let reads = 0;
let stopped = false;
const operationalSession = {
  identify: async () => ({ ecmId: 'TEST-ECM' }),
  dtc: { read: async () => ++reads === 1
    ? { outcome: 'faults', codes: [{ label: '7-1' }] }
    : { outcome: 'clean', codes: [] } },
};
const success = await createDtcClearGate({
  ...base,
  session: operationalSession,
  stopLive: async () => { stopped = true; },
}).dtc.clear({ confirm: true, repaired: true, reason: 'replaced EOT sensor' });
assert.equal(stopped, true);
assert.equal(clearCount, 1);
assert.deepEqual(success, { cleared: true, before: ['7-1'], after: [] });
assert.equal(events.at(-1).result, 'cleared');
assert.equal(events.at(-1).vehicleId, 'SHOP-VEHICLE-01');
assert.equal(events.at(-1).operatorId, 'tech-01');

console.log('Honda DTC write-gate tests passed ✓');
