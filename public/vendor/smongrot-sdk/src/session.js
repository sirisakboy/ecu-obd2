// Session state machine over a Transport (kline.session). Level 1 only:
// identity, live data, DTC read. Sends no write, erase or flash frame: every
// transmit goes through #request, which enforces the read-only ALLOWED_TX.
import * as core from './core.js';
import { SmongrotError } from './transport.js';

const { SPEC, fromHex, toHex } = core;
const K = SPEC.kline, L = SPEC.live;
const step = (id) => K.session.steps.find((s) => s.id === id);

/** Defaults = what the app uses (kline.timing, kline.wake, live.polling). */
export const DEFAULT_TIMING = Object.freeze({
  wakeLowMs: K.wake.low_ms,
  wakeIdleMs: K.wake.idle_after_ms,
  wakeTries: 4,
  commandQuietMs: K.timing.command_quiet_ms,
  commandTimeoutMs: K.timing.command_timeout_ms,
  tableQuietMs: K.timing.table_read_quiet_ms,
  tableTimeoutMs: K.timing.table_read_timeout_ms,
  ecmIdTries: step('ecm_id').retry.tries,
  ecmIdGapMs: step('ecm_id').retry.gap_ms,
  dtcGapMs: SPEC.dtc.read.gap_ms,
  liveTickUnitMs: L.polling.tick_unit_ms,
  liveTargetTickMs: L.polling.usb_target_tick_ms,
  liveMinGapMs: L.polling.min_gap_between_frames_ms,
});

const START_COMM = fromHex(step('start_comm').request);
const LIVENESS = step('liveness').requests.map((r) => fromHex(r.request));
const START_DIAG = fromHex(step('start_diag').request);
const ECM_ID = fromHex(step('ecm_id').request);

// Read-only allowlist: the only frames this SDK may ever transmit — session
// bring-up (kline.session steps), live table requests (live.profiles) and DTC
// read frames (dtc.read.requests). #request refuses anything else with
// FRAME_NOT_ALLOWED before a byte reaches the transport.
const ALLOWED_TX = new Set([
  ...K.session.steps.flatMap((s) => [s.request, ...(s.requests ?? []).map((r) => r.request)].filter(Boolean)),
  ...SPEC.live.profiles.flatMap((p) => Object.values(p.tables).map((t) => t.request)),
  ...SPEC.dtc.read.requests.map((r) => r.request),
].map((f) => toHex(fromHex(f))));

/** Read-back cap of one request (kline level 1; replies are far smaller). */
const MAX_RX = 4096;

/**
 * Open a level-1 session: wake, StartComm, liveness, StartDiag.
 * @param {import('./index.js').Transport} transport
 * @param {import('./index.js').ConnectOptions} [opts]
 */
export async function connect(transport, opts = {}) {
  const s = new Session(transport, opts);
  await s._open();
  return s;
}

export class Session {
  constructor(transport, opts) {
    this.t = transport;
    this.opts = opts;
    this.timing = { ...DEFAULT_TIMING, ...(opts.timing ?? {}) };
    this.sleep = opts.sleep ?? ((ms) => new Promise((r) => setTimeout(r, ms)));
    this.now = opts.now ?? (() => Date.now());
    this.matchV2 = opts.matchV2 ?? false;
    this.state = 'idle';
    this._diagId = null;
    this._identity = null;
    this.dtc = { read: (o) => this._readDtc(o) };
  }

  _need(state) {
    if (this.state !== state) throw new SmongrotError('BAD_STATE', `session is ${this.state}, needs ${state}`);
  }

  async #wake() {
    const t = this.t, ms = this.timing.wakeLowMs;
    if (t.flush) await t.flush();
    if (t.wake) await t.wake(ms);
    else if (t.setBreak) { await t.setBreak(true); await this.sleep(ms); await t.setBreak(false); }
    else throw new SmongrotError('NO_WAKE', 'transport has neither wake() nor setBreak()');
    await this.sleep(this.timing.wakeIdleMs);
  }

  async _open() {
    this._need('idle');
    this.state = 'waking';
    let up = false;
    for (let i = 0; i < this.timing.wakeTries && !up; i++) {
      await this.#wake();
      await this.#request(START_COMM);
      for (const probe of LIVENESS) {
        if ((await this.#request(probe)).reply.length) { up = true; break; }
      }
    }
    if (!up) { this.state = 'idle'; throw new SmongrotError('ECU_SILENT', 'no answer after wake (key ON? cable on the DLC?)'); }
    const diag = await this.#request(START_DIAG);
    this._diagId = core.ecmIdFrom(diag.reply);
    this.state = 'ready';
  }

  /**
   * Send one allowlisted frame (bytes incl. checksum) and collect the read-back
   * until quietMs of silence or timeoutMs (kline.timing). Private: the SDK is
   * read-only, so only the spec's read frames may ever be sent. Returns the
   * echo-strip result.
   */
  async #request(bytes, { quietMs = this.timing.commandQuietMs, timeoutMs = this.timing.commandTimeoutMs } = {}) {
    if (this.state === 'closed') throw new SmongrotError('CLOSED', 'session closed');
    const tx = Array.from(bytes);
    if (!ALLOWED_TX.has(toHex(tx))) {
      throw new SmongrotError('FRAME_NOT_ALLOWED', `frame is not in the level-1 read allowlist: ${toHex(tx)}`);
    }
    if (this.t.flush) await this.t.flush();
    await this.t.write(Uint8Array.from(tx));
    const raw = [];
    const deadline = this.now() + timeoutMs;
    for (;;) {
      const left = deadline - this.now();
      if (left <= 0) break;
      const c = await this.t.read(Math.min(quietMs, left));
      if (!c || c.length === 0) break;
      if (raw.length + c.length > MAX_RX) {
        throw new SmongrotError('RESPONSE_TOO_LARGE', `read-back exceeds ${MAX_RX} bytes`);
      }
      for (let i = 0; i < c.length; i++) raw.push(c[i]);
    }
    return { ...core.peelEcho(raw, tx), raw };
  }

  /** live.reply_extraction over one table read (spec requests only). @returns {Promise<number[]|null>} */
  async #readTable(request, headerLen, dataLen) {
    const req = typeof request === 'string' ? fromHex(request) : Array.from(request);
    const r = await this.#request(req, { quietMs: this.timing.tableQuietMs, timeoutMs: this.timing.tableTimeoutMs });
    return core.extractData(r.reply, req, headerLen, dataLen);
  }

  /** ECM-ID read with retries and the StartDiag fallback (kline.session ecm_id). */
  async identify() {
    this._need('ready');
    if (this._identity) return this._identity;
    let id = null;
    for (let i = 0; i < this.timing.ecmIdTries && !id; i++) {
      if (i > 0) await this.sleep(this.timing.ecmIdGapMs);
      id = core.ecmIdFrom((await this.#request(ECM_ID)).reply);
    }
    const source = id ? 'id_frame' : this._diagId ? 'start_diag' : null;
    id = id ?? this._diagId;
    let model = null;
    if (id && this.opts.lookupModel) {
      try { model = (await this.opts.lookupModel(id)) ?? null; } catch { model = null; }
    }
    this._identity = { ecmId: id, ecmIdBytes: id ? fromHex(id.replace(/(..)/g, '$1 ')) : null, source, model };
    return this._identity;
  }

  _makerHint() {
    if (this.opts.makerHint) return this.opts.makerHint;
    const m = this._identity?.model;
    return core.makerForPartCode(m?.partCode) ?? m?.maker ?? null;
  }

  /** Probe live tables and pick a profile (live.detection, incl. the pinned
   *  step: a profile pinned to the identified ECM-ID may read its own primary
   *  request, e.g. the empty-0x17 PCX160 layout). */
  async detect() {
    this._need('ready');
    const ecmId = (await this.identify()).ecmId;
    for (const { table, def } of core.probeTables()) {
      let d = null;
      for (let i = 0; i < L.detection.tries_per_table && d === null; i++) {
        d = await this.#readTable(def.request, def.reply_header_len, def.data_len);
      }
      if (d === null) continue;
      const c = core.chooseProfile(table, d, { makerHint: this._makerHint(), matchV2: this.matchV2, ecmId });
      if (c) return { profile: c.profile.id, method: c.method, mismatch: c.mismatch };
    }
    for (const p of core.pinnedProfiles(ecmId)) {
      const t = p.tables[p.primary];
      let d = null;
      for (let i = 0; i < L.detection.tries_per_table && d === null; i++) {
        d = await this.#readTable(t.request, t.reply_header_len, t.data_len);
      }
      if (d !== null && core.profileMatches(p, { [p.primary]: d }, this.matchV2)) {
        const hint = this._makerHint();
        return { profile: p.id, method: 'pinned', mismatch: hint !== null && p.maker !== null && p.maker !== hint };
      }
    }
    return null;
  }

  /**
   * Poll live data. Async iterator of frames; `onFrame` is also called per frame.
   * One primary read per tick and at most one due secondary (live.polling).
   * A frame whose primary read failed has primaryOk false and the primary's
   * fields absent (never stale values).
   * @param {import('./index.js').LiveOptions} [o]
   */
  async *live(o = {}) {
    this._need('ready');
    const ident = await this.identify();
    let pid = o.profile;
    if (!pid) {
      const d = await this.detect();
      if (!d) throw new SmongrotError('LIVE_UNSUPPORTED', 'no live table answered');
      pid = d.profile;
    }
    const p = core.profileById(pid);
    if (!p) throw new SmongrotError('BAD_PROFILE', `unknown profile ${pid}`);
    const secondaries = Object.keys(p.tables).filter((t) => t !== p.primary);
    const lastTry = {}, misses = {};
    let rr = 0;
    const data = {};
    this.state = 'live';
    try {
      while (!o.signal?.aborted && this.state === 'live') {
        const t0 = this.now();
        const pd = p.tables[p.primary];
        const prim = await this.#readTable(pd.request, pd.reply_header_len, pd.data_len);
        if (prim) data[p.primary] = prim; else delete data[p.primary];
        const due = secondaries.filter((id) => {
          const td = p.tables[id];
          if (td.give_up_after_misses && (misses[id] ?? 0) >= td.give_up_after_misses) return false;
          return lastTry[id] === undefined || this.now() - lastTry[id] >= td.poll_every_ticks * this.timing.liveTickUnitMs;
        });
        if (due.length) {
          const id = due[rr++ % due.length], td = p.tables[id];
          lastTry[id] = this.now();
          const d = await this.#readTable(td.request, td.reply_header_len, td.data_len);
          if (d) { data[id] = d; misses[id] = 0; } else if (prim) misses[id] = (misses[id] ?? 0) + 1;
        }
        const fields = core.decodeLive(p, data, { ecmId: ident.ecmId, matchV2: this.matchV2 });
        const frame = {
          at: this.now(), profile: p.id, primaryOk: !!prim,
          match: core.profileMatches(p, data, this.matchV2),
          engine: core.engineState(fields),
          fields,
        };
        o.onFrame?.(frame);
        yield frame;
        const el = this.now() - t0;
        await this.sleep(Math.max(this.timing.liveTargetTickMs - Math.max(el, 0), this.timing.liveMinGapMs));
      }
    } finally {
      if (this.state === 'live') this.state = 'ready';
    }
  }

  /** DTC read (dtc.read / read_decode / maker_rule). Result always says beta. */
  async _readDtc({ maker } = {}) {
    this._need('ready');
    const mk = maker ?? this._makerHint();
    const replies = [];
    for (const [i, r] of SPEC.dtc.read.requests.entries()) {
      if (i > 0) await this.sleep(this.timing.dtcGapMs);
      replies.push({ sub: r.sub, reply: (await this.#request(fromHex(r.request))).reply });
    }
    const answered = replies.filter((r) => r.reply.length > 0 && !r.reply.includes(0x7f));
    const hasData = answered.some((r) => r.reply.slice(4, -1).some((b) => b !== 0));
    const base = answered.length === 0 ? 'failed' : hasData ? 'unreadable' : 'clean';
    let outcome = base, labels = [];
    let reason = base === 'failed' ? 'no_reply' : base === 'unreadable' ? 'maker_unknown' : null;
    if (mk === 'keihin' && base !== 'failed') {
      const codes = core.decodeDtcReplies(answered.map((r) => r.reply), answered.map((r) => r.sub));
      if (codes === null) { outcome = 'unreadable'; reason = 'bad_payload'; }
      else { reason = null; if (codes.length) { outcome = 'faults'; labels = codes; } }
    }
    return {
      beta: true,
      status: SPEC.dtc.status,
      outcome,
      reason,
      maker: mk,
      codes: labels.map((label) => ({ label, ...(core.describeDtc(label) ?? { meaning: null, critical: false, benchConfirmed: false }) })),
      replies: replies.map((r) => ({ sub: r.sub, hex: toHex(r.reply) })),
    };
  }

  async close() {
    this.state = 'closed';
    if (this.t.close) await this.t.close();
  }
}
