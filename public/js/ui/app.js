// Main application: connection flow, live-data polling, DTCs, UI.
import { ELM327, OBDError } from '../protocol/elm327.js';
import { PIDS, DTC_INFO, READINESS_BITS } from '../protocol/pids.js';
import { createSimulatorTransport } from '../transport/simulator.js';
import { createBluetoothTransport } from '../transport/bluetooth.js';
import { createSerialTransport } from '../transport/serial.js';
import { createGauge, createTile } from './gauges.js';

const $ = (sel) => document.querySelector(sel);

const LIVE_PIDS = [0x01, 0x0c, 0x0d, 0x0e, 0x08, 0x24, 0x25, 0x2f, 0x0b, 0x11, 0x04, 0x05, 0x42];

const state = {
  transport: null,
  obd: null,
  connected: false,
  busy: false,
  device: 'sim',
  protocolName: null,
  unit: 'metric',
  interval: 250,
  pollTimer: null,
  pollIndex: 0,
  pollBusy: false,
  chunks: [],
  dtcs: [],
  vin: '',
  mil: false,
  engineRunning: false,
  closedLoop: false,
  sim: null,
  latest: {}, // pid → decoded raw value
};

let toastTimer = null;

// ------------------------------------------------------------------- logging

const logEl = $('#log');
function logLine(msg, dir = 'info', kind = null) {
  const line = document.createElement('div');
  line.className = 'logline ' + (kind || dir);
  const t = new Date().toLocaleTimeString('en-GB', { hour12: false });
  const arrow = dir === 'send' ? '»' : dir === 'recv' ? '«' : '•';
  line.innerHTML = `<span class="log-time">${t}</span> <span class="log-arrow">${arrow}</span> <span class="log-msg"></span>`;
  line.querySelector('.log-msg').textContent = msg;
  logEl.appendChild(line);
  while (logEl.children.length > 400) logEl.removeChild(logEl.firstChild);
  logEl.scrollTop = logEl.scrollHeight;
}

function toast(msg, isError = false) {
  const t = $('#toast');
  t.textContent = msg;
  t.className = 'toast' + (isError ? ' error' : '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.add('hidden'), 3500);
}

// -------------------------------------------------------------------- units

const disp = {
  speed: (v) => (state.unit === 'metric' ? v : v * 0.621371),
  speedUnit: () => (state.unit === 'metric' ? 'km/h' : 'mph'),
  temp: (v) => (state.unit === 'metric' ? v : (v * 9) / 5 + 32),
  tempUnit: () => (state.unit === 'metric' ? '°C' : '°F'),
};

// -------------------------------------------------------------------- gauges

let gauges = {};
let tiles = {};

function buildGauges() {
  const metric = state.unit === 'metric';
  const rpm = createGauge($('#gauge-rpm'), {
    label: 'RPM', min: 0, max: 8000, redline: 6500, ticks: 8,
    labelFormat: (v) => (v / 1000).toString(), format: (v) => v.toFixed(0),
  });
  const speed = createGauge($('#gauge-speed'), {
    label: 'SPEED', unit: disp.speedUnit(), min: 0, max: metric ? 240 : 150, ticks: 8,
    labelFormat: (v) => String(Math.round(v / 30) * 30), format: (v) => v.toFixed(0),
  });
  const coolant = createGauge($('#gauge-coolant'), {
    label: 'COOLANT', unit: disp.tempUnit(), min: metric ? -20 : -4, max: metric ? 140 : 284,
    redline: metric ? 110 : 230, ticks: 8,
    labelFormat: (v) => String(Math.round(v)),
    format: (v) => v.toFixed(0),
  });
  const fuel = createGauge($('#gauge-fuel'), {
    label: 'FUEL', unit: '%', min: 0, max: 100, ticks: 10,
    labelFormat: (v) => (v % 25 === 0 ? String(v) : ''), format: (v) => v.toFixed(0),
  });
  gauges = { rpm, speed, coolant, fuel };

  tiles = {
    throttle: createTile($('#tile-throttle'), { format: (v) => v.toFixed(0), unit: '%' }),
    airtemp: createTile($('#tile-airtemp'), { format: (v) => v.toFixed(0), unit: disp.tempUnit() }),
    maf: createTile($('#tile-maf'), { format: (v) => v.toFixed(1), unit: 'g/s' }),
    voltage: createTile($('#tile-voltage'), { format: (v) => v.toFixed(1), unit: 'V' }),
    map: createTile($('#tile-map'), { format: (v) => v.toFixed(0), unit: 'kPa' }),
    o2: createTile($('#tile-o2'), { format: (v) => v.toFixed(2), unit: 'V' }),
    trimst: createTile($('#tile-trimst'), { format: (v) => v.toFixed(2), unit: '%', signed: true }),
    trimlt: createTile($('#tile-trimlt'), { format: (v) => v.toFixed(2), unit: '%', signed: true }),
  };

  // re-render with whatever we already have
  render();
}

function resetGauges() {
  for (const g of Object.values(gauges)) g.reset();
  for (const t of Object.values(tiles)) t.reset();
}

// --------------------------------------------------------------------- render

function render() {
  const l = state.latest;
  if (l[0x01]) {
    state.engineRunning = l[0x01].running;
    state.closedLoop = l[0x01].closedLoop;
    state.mil = l[0x01].mil || state.dtcs.length > 0;
    updateBadges();
  }
  if (l[0x0c] != null) gauges.rpm.set(l[0x0c]);
  if (l[0x0d] != null) gauges.coolant.set(disp.temp(l[0x0d]));
  if (l[0x08] != null) gauges.speed.set(disp.speed(l[0x08]));
  if (l[0x24] != null) gauges.fuel.set(l[0x24]);
  if (l[0x0e] != null) tiles.throttle.set(l[0x0e]);
  if (l[0x25] != null) tiles.airtemp.set(disp.temp(l[0x25]));
  if (l[0x42] != null) tiles.maf.set(l[0x42]);
  if (l[0x2f] != null) tiles.voltage.set(l[0x2f]);
  if (l[0x0b] != null) tiles.map.set(l[0x0b]);
  if (l[0x11] != null) tiles.o2.set(l[0x11]);
  if (l[0x04] != null) tiles.trimst.set(l[0x04]);
  if (l[0x05] != null) tiles.trimlt.set(l[0x05]);
}

function updateBadges() {
  $('#mil-lamp').classList.toggle('hidden', !state.mil);
  const eng = $('#engine-badge');
  eng.classList.remove('hidden');
  eng.textContent = state.engineRunning ? 'ENGINE ON' : 'ENGINE OFF';
  eng.className = 'badge ' + (state.engineRunning ? 'ok' : 'muted');
  if (state.closedLoop) eng.title = 'Closed-loop (fuel control active)';
}

function setConnStatus(mode) {
  // mode: 'off' | 'ok' | 'error'
  const dot = $('#conn-dot');
  dot.className = 'dot ' + mode;
  $('#conn-text').textContent = mode === 'ok' ? 'Connected' : mode === 'error' ? 'Error' : 'Disconnected';
}

function updateProtocolBadge() {
  const b = $('#proto-badge');
  if (state.protocolName) {
    b.textContent = state.protocolName;
    b.classList.remove('hidden');
  } else {
    b.classList.add('hidden');
  }
}

// -------------------------------------------------------------------- polling

function startPolling() {
  stopPolling();
  state.chunks = state.obd.chunkPids(LIVE_PIDS);
  state.pollIndex = 0;
  const tick = async () => {
    if (!state.connected || state.pollBusy) return;
    state.pollBusy = true;
    const chunk = state.chunks[state.pollIndex % state.chunks.length];
    state.pollIndex++;
    try {
      const values = await state.obd.readPids(chunk);
      Object.assign(state.latest, values);
      render();
    } catch (e) {
      if (/closed/i.test(e.message)) {
        // link dropped (adapter unplug / BLE disconnect)
        logLine(`Connection lost: ${e.message}`, 'info', 'error');
        disconnect();
        return;
      }
      logLine(`poll: ${e.message}`, 'info', 'warn');
      if (/NAK|Timeout/i.test(e.message)) setConnStatus('error');
    } finally {
      state.pollBusy = false;
    }
  };
  state.pollTimer = setInterval(tick, state.interval);
  tick();
}

function stopPolling() {
  if (state.pollTimer) {
    clearInterval(state.pollTimer);
    state.pollTimer = null;
  }
  state.pollBusy = false;
}

// ---------------------------------------------------------------------- DTCs

function renderDTCs() {
  const list = $('#dtc-list');
  list.innerHTML = '';
  if (!state.dtcs.length) {
    const li = document.createElement('li');
    li.className = 'dtc-empty';
    li.textContent = 'No stored DTCs — no active fault codes.';
    list.appendChild(li);
  } else {
    for (const code of state.dtcs) {
      const li = document.createElement('li');
      li.className = 'dtc-row';
      li.innerHTML = `<span class="dtc-code">${code}</span><span class="dtc-desc"></span>`;
      li.querySelector('.dtc-desc').textContent = DTC_INFO[code] || 'Manufacturer specific code';
      li.title = 'Click to read freeze frame';
      li.addEventListener('click', () => showFreeze(code));
      list.appendChild(li);
    }
  }
  state.mil = state.mil || state.dtcs.length > 0;
  updateBadges();
}

async function readDTCs() {
  if (!state.obd) return;
  logLine('Reading DTCs (mode 03)…', 'info');
  try {
    state.dtcs = await state.obd.readDTCs();
    renderDTCs();
    // readiness (best effort)
    try {
      const mask = await state.obd.readReadiness();
      renderReadiness(mask);
    } catch {
      $('#readiness').classList.add('hidden');
    }
  } catch (e) {
    toast(`DTC read failed: ${e.message}`, true);
    logLine(e.message, 'info', 'error');
  }
}

function renderReadiness(mask) {
  const box = $('#readiness');
  box.innerHTML = '';
  const title = document.createElement('span');
  title.className = 'readiness-title';
  title.textContent = 'Readiness group 1:';
  box.appendChild(title);
  for (const [name, bit] of READINESS_BITS) {
    const s = document.createElement('span');
    const ok = !!(mask & (1 << bit));
    s.className = 'readiness-item ' + (ok ? 'ok' : 'fail');
    s.textContent = `${ok ? '✓' : '✗'} ${name}`;
    box.appendChild(s);
  }
  box.classList.remove('hidden');
}

const FREEZE_LABELS = [
  ['speedKmh', 'Speed', (v) => `${disp.speed(v).toFixed(0)} ${disp.speedUnit()}`],
  ['rpm', 'Engine RPM', (v) => v.toFixed(0)],
  ['coolantC', 'Coolant temp', (v) => `${disp.temp(v).toFixed(0)} ${disp.tempUnit()}`],
  ['fuelPct', 'Fuel level', (v) => v.toFixed(0) + ' %'],
  ['throttlePct', 'Throttle', (v) => v.toFixed(0) + ' %'],
  ['voltage', 'System voltage', (v) => v.toFixed(2) + ' V'],
  ['maf', 'MAF', (v) => v.toFixed(1) + ' g/s'],
  ['airTempC', 'Intake air temp', (v) => `${disp.temp(v).toFixed(0)} ${disp.tempUnit()}`],
];

async function showFreeze(code) {
  const box = $('#freeze');
  box.classList.remove('hidden');
  box.innerHTML = `<div class="freeze-title">Freeze frame — ${code}</div>`;
  try {
    const ff = await state.obd.readFreezeFrameDtc(code);
    const rows = FREEZE_LABELS.filter(([k]) => ff[k] != null);
    if (!rows.length) {
      box.insertAdjacentHTML('beforeend', '<div class="dtc-empty">ECU returned no freeze-frame data.</div>');
      return;
    }
    const grid = document.createElement('div');
    grid.className = 'freeze-grid';
    for (const [key, label, fmt] of rows) {
      grid.insertAdjacentHTML('beforeend',
        `<div class="freeze-item"><span class="freeze-label">${label}</span><span class="freeze-value mono">${fmt(ff[key])}</span></div>`);
    }
    box.appendChild(grid);
  } catch (e) {
    box.insertAdjacentHTML('beforeend', `<div class="dtc-empty">No freeze frame: ${e.message}</div>`);
  }
}

async function clearDTCs() {
  if (!state.obd) return;
  if (!confirm('Clear all DTCs and readiness memory? (OBD mode 04)')) return;
  try {
    await state.obd.clearDTCs();
    toast('DTCs cleared');
    state.latest = {};
    state.dtcs = [];
    renderDTCs();
    render();
  } catch (e) {
    toast(`Clear failed: ${e.message}`, true);
  }
}

// ------------------------------------------------------------------ connect

async function connect() {
  if (state.busy) return;
  state.busy = true;
  const btn = $('#connect-btn');
  btn.disabled = true;
  btn.textContent = 'Connecting…';

  try {
    const device = state.device;
    let transport;
    if (device === 'sim') {
      const { transport: t, car } = createSimulatorTransport({ log: (m, d, k) => logLine(m, d, k) });
      transport = t;
      state.sim = car;
      logLine('Simulator created (CAN 413, virtual 4-cyl engine)');
    } else if (device === 'bluetooth') {
      transport = await createBluetoothTransport({ log: (m) => logLine(m, 'info') });
      state.sim = null;
    } else {
      transport = await createSerialTransport({ log: (m) => logLine(m, 'info'), baudRate: Number($('#baud').value) });
      state.sim = null;
    }

    await transport.init();

    const obd = new ELM327(transport, { log: (m, d, k) => logLine(m, d, k) });
    await obd.reset();
    logLine(`Adapter firmware: ${obd.version || 'unknown'}`, 'info');
    await obd.setup();

    // protocol
    const protoSel = $('#protocol').value;
    if (protoSel === 'auto') {
      const det = await obd.detectProtocol();
      if (det && det.atsp) {
        await obd.setProtocol(det.name);
        logLine(`Auto-detected protocol: ${det.name} (0X${det.code})`, 'info');
      } else {
        logLine('Protocol auto-detect: nothing found — will try raw requests', 'info', 'warn');
      }
    } else {
      await obd.setProtocol(protoSel);
    }
    state.protocolName = obd.protocolName;
    updateProtocolBadge();

    state.transport = transport;
    state.obd = obd;
    state.connected = true;
    state.latest = {};
    state.dtcs = [];

    setConnStatus('ok');
    setConnectedUI(true);
    buildGauges();

    // VIN (best effort)
    try {
      state.vin = await obd.readVin();
      $('#vin').textContent = state.vin;
    } catch (e) {
      state.vin = '';
      $('#vin').textContent = '';
      logLine(`VIN: ${e.message}`, 'info', 'warn');
    }

    // initial DTC read
    try {
      state.dtcs = await obd.readDTCs();
      renderDTCs();
    } catch (e) {
      logLine(`Initial DTC read: ${e.message}`, 'info', 'warn');
    }
    updateBadges();

    startPolling();
    if (device === 'sim') $('#sim-panel').classList.remove('hidden');
    logLine('Connected. Live data polling started.', 'info', 'ok');
  } catch (e) {
    logLine(`Connect failed: ${e.message}`, 'info', 'error');
    toast(`Connect failed: ${e.message}`, true);
    await cleanup();
  } finally {
    state.busy = false;
    btn.disabled = false;
  }
}

function setConnectedUI(on) {
  $('#connect-btn').textContent = on ? 'Disconnect' : 'Connect';
  $('#gauge-grid').classList.toggle('hidden', !on);
  $('#tile-grid').classList.toggle('hidden', !on);
  ['device', 'protocol', 'baud', 'interval', 'units'].forEach((id) => {
    const el = document.getElementById(id);
    if (id === 'interval' || id === 'units') el.disabled = !on;
    else el.disabled = on;
  });
}

async function cleanup() {
  stopPolling();
  state.connected = false;
  if (state.transport) {
    try {
      await state.transport.close();
    } catch {
      /* noop */
    }
  }
  state.obd = null;
  state.transport = null;
  state.latest = {};
  state.sim = null;
  setConnStatus('off');
  updateProtocolBadge();
  $('#vin').textContent = '';
  $('#sim-panel').classList.add('hidden');
  $('#readiness').classList.add('hidden');
  $('#freeze').classList.add('hidden');
  $('#mil-lamp').classList.add('hidden');
  $('#engine-badge').classList.add('hidden');
  const list = $('#dtc-list');
  list.innerHTML = '<li class="dtc-empty">Not read yet — connect and press “Read (03)”.</li>';
  resetGauges();
  setConnectedUI(false);
}

async function disconnect() {
  await cleanup();
  logLine('Disconnected.', 'info');
}

// -------------------------------------------------------------------- wiring

async function wire() {
  const deviceSel = $('#device');
  deviceSel.addEventListener('change', () => {
    state.device = deviceSel.value;
    $('#baud-label').classList.toggle('hidden', state.device !== 'serial');
  });

  $('#connect-btn').addEventListener('click', () => {
    if (state.connected) disconnect();
    else connect();
  });

  $('#protocol').addEventListener('change', (e) => {
    logLine(`Protocol setting: ${e.target.value}`, 'info');
  });

  $('#interval').addEventListener('change', (e) => {
    state.interval = Number(e.target.value);
    if (state.connected) startPolling();
  });

  $('#units').addEventListener('change', (e) => {
    state.unit = e.target.value;
    if (state.connected) buildGauges();
    else {
      const u = $('#tile-airtemp')?.querySelector('.tile-unit');
      if (u) u.textContent = disp.tempUnit();
    }
  });

  // DTC buttons
  $('#dtc-read').addEventListener('click', readDTCs);
  $('#dtc-clear').addEventListener('click', clearDTCs);

  // log
  $('#log-clear').addEventListener('click', () => {
    logEl.innerHTML = '';
  });

  // simulator controls
  const simDtcSel = $('#sim-dtc');
  for (const code of ['P0301', 'P0300', 'P0420', 'P0442', 'P0135', 'P0030', 'P0171', 'P0101', 'P0562', 'P0700']) {
    const opt = document.createElement('option');
    opt.value = code;
    opt.textContent = `${code} — ${DTC_INFO[code] || ''}`;
    simDtcSel.appendChild(opt);
  }

  $('#sim-ignition').addEventListener('change', (e) => {
    if (state.sim) {
      state.sim.setIgnition(e.target.checked);
      logLine(`Simulator: ignition ${e.target.checked ? 'ON' : 'OFF'}`, 'info');
    }
  });

  const throttle = $('#sim-throttle');
  throttle.addEventListener('input', () => {
    $('#sim-throttle-val').textContent = throttle.value + '%';
    if (state.sim) state.sim.setThrottle(Number(throttle.value) / 100);
  });

  $('#sim-inject').addEventListener('click', async () => {
    if (!state.sim) return;
    const code = simDtcSel.value;
    state.sim.injectDTC(code);
    logLine(`Simulator: injected ${code} — re-reading DTCs via OBD…`, 'info');
    await readDTCs();
  });

  $('#sim-clear').addEventListener('click', async () => {
    if (!state.sim) return;
    try {
      await state.obd.clearDTCs();
      state.latest = {};
      render();
      await readDTCs();
      toast('DTCs cleared via OBD mode 04');
    } catch (e) {
      toast(`Clear failed: ${e.message}`, true);
    }
  });
}

wire();
logLine('ECU OBD2 ready. Pick a device and press Connect.', 'info');
