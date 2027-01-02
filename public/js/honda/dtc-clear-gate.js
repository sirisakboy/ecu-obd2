// Deliberately incomplete write-gate for Honda DTC clear.
// No clear frame is transmitted until a model/ECM-specific procedure is
// captured from Honda MCS/HDS and supplied as a verified adapter.
export class DtcClearGateError extends Error {
  constructor(code, message) {
    super(message);
    this.name = 'DtcClearGateError';
    this.code = code;
  }
}

export function createLocalDtcAuditSink(storage = globalThis.localStorage) {
  return (entry) => {
    if (!storage) throw new Error('Persistent browser storage is unavailable');
    const key = 'honda-dtc-clear-audit-v1';
    let rows = [];
    try { rows = JSON.parse(storage.getItem(key) || '[]'); } catch { rows = []; }
    rows.push(entry);
    storage.setItem(key, JSON.stringify(rows.slice(-500)));
  };
}

export function installDtcClearGate(session, options) {
  const gate = createDtcClearGate({ ...options, session });
  // The SDK exposes a plain public dtc facade; its own protocol/session logic
  // remains untouched. clear() stays blocked without an ECM-specific procedure.
  session.dtc = Object.freeze({ ...session.dtc, clear: gate.dtc.clear });
  return session;
}

export function createDtcClearGate({
  session,
  vehicleId,
  operatorId,
  stopLive = null,
  assertEngineOff = null,
  clearProcedure = null,
  audit = createLocalDtcAuditSink(),
  now = () => new Date().toISOString(),
}) {
  if (!session?.dtc?.read) throw new TypeError('A Honda diagnostic session with dtc.read() is required');
  const readDtc = session.dtc.read;

  const record = (entry, { required = false } = {}) => {
    try {
      audit({
        at: now(),
        action: 'honda.dtc.clear',
        vehicleId: String(vehicleId || 'unknown'),
        operatorId: String(operatorId || 'unknown'),
        ...entry,
      });
      return true;
    } catch (error) {
      if (required) throw new DtcClearGateError('AUDIT_LOG_FAILED', `Could not persist the required audit record: ${error.message}`);
      return false;
    }
  };

  return {
    dtc: {
      read: (...args) => readDtc(...args),
      async clear({ confirm = false, repaired = false, reason = '' } = {}) {
        const why = String(reason).trim();
        const context = { reason: why, ecmId: null };
        if (!String(vehicleId || '').trim() || !String(operatorId || '').trim()) {
          record({ ...context, result: 'rejected', detail: 'vehicle and operator identity required' });
          throw new DtcClearGateError('AUDIT_CONTEXT_REQUIRED', 'Vehicle ID and operator ID are required for the audit log.');
        }
        if (confirm !== true || repaired !== true || why.length < 5) {
          record({ ...context, result: 'rejected', detail: 'confirmation, repaired acknowledgement, and reason required' });
          throw new DtcClearGateError('CONFIRMATION_REQUIRED', 'Confirm the repair, acknowledge the vehicle is repaired, and enter a reason of at least 5 characters.');
        }

        try {
          if (typeof stopLive !== 'function') {
            throw new DtcClearGateError('LIVE_STOP_REQUIRED', 'A live-data stop callback is required before clearing.');
          }
          if (typeof assertEngineOff !== 'function') {
            throw new DtcClearGateError('ENGINE_OFF_CHECK_REQUIRED', 'An engine-off verification callback is required before clearing.');
          }
          await stopLive();
          const engineOff = await assertEngineOff();
          if (engineOff !== true) {
            throw new DtcClearGateError('ENGINE_NOT_CONFIRMED_OFF', 'Engine-off state must be confirmed before clearing codes.');
          }
          const identity = session.identify ? await session.identify() : null;
          context.ecmId = identity?.ecmId || null;
          if (!context.ecmId) {
            throw new DtcClearGateError('ECM_ID_REQUIRED', 'Could not identify this ECU; no clear command was sent.');
          }
          const beforeResult = await readDtc();
          if (!['faults', 'clean'].includes(beforeResult?.outcome)) {
            throw new DtcClearGateError('DTC_READ_UNAVAILABLE', 'Could not get a reliable DTC reading before clear; no clear command was sent.');
          }
          const before = (beforeResult.codes || []).map((item) => typeof item === 'string' ? item : item.label);
          const procedure = clearProcedure;
          if (!procedure || procedure.benchVerified !== true || typeof procedure.clear !== 'function' ||
              !Array.isArray(procedure.ecmIds) || !procedure.ecmIds.includes(context.ecmId)) {
            throw new DtcClearGateError('CLEAR_PROTOCOL_UNVERIFIED', 'No bench-verified clear procedure is registered for this exact ECM. No write command was sent.');
          }

          record({ ...context, before, result: 'started' }, { required: true });
          await procedure.clear({ ecmId: context.ecmId, before: [...before], reason: why });
          const afterResult = await readDtc();
          if (!['faults', 'clean'].includes(afterResult?.outcome)) {
            throw new DtcClearGateError('POST_CLEAR_READ_UNAVAILABLE', 'Clear was acknowledged but the follow-up DTC read was inconclusive.');
          }
          const after = (afterResult.codes || []).map((item) => typeof item === 'string' ? item : item.label);
          const cleared = afterResult.outcome === 'clean' && after.length === 0;
          const result = { cleared, before, after };
          record({ ...context, before, after, result: cleared ? 'cleared' : 'codes_remain' });
          return result;
        } catch (error) {
          record({ ...context, result: 'failed', errorCode: error.code || 'CLEAR_FAILED', detail: error.message });
          throw error;
        }
      },
    },
  };
}
