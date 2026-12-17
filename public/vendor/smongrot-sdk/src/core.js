// Pure protocol core: no I/O, no timers. Every rule is read from the bundled
// spec (spec.generated.js); comments cite the spec key.
import SPEC from './spec.generated.js';

export { SPEC };

/** @param {string} s @returns {number[]} */
export const fromHex = (s) => (s.trim() ? s.trim().split(/\s+/).map((h) => parseInt(h, 16)) : []);
/** @param {ArrayLike<number>} b @returns {string} */
export const toHex = (b) => Array.from(b, (x) => x.toString(16).toUpperCase().padStart(2, '0')).join(' ');

const sum8 = (b, from = 0, len = b.length - from) => {
  let s = 0;
  for (let i = from; i < from + len; i++) s = (s + b[i]) & 0xff;
  return s;
};

/** kline.checksum.compute */
export const checksum = (body) => (0x100 - sum8(body)) & 0xff;
/** kline.checksum.verify */
export const isValidFrame = (frame) => frame.length > 0 && sum8(frame) === 0;

/** kline.echo_strip.valid_reply_at */
export function validReplyLength(raw, p) {
  if (p < 0 || p + 2 > raw.length) return null;
  const L = raw[p + 1];
  if (L < 4 || p + L > raw.length) return null;
  return sum8(raw, p, L) === 0 ? L : null;
}

/** kline.echo_strip.rules */
export function peelEcho(raw, tx) {
  const n = tx.length;
  const r = Array.from(raw);
  if (n > 0 && r.length >= n && tx.every((b, i) => r[i] === b)) return { echo: true, distorted: false, reply: r.slice(n) };
  if (n > 0 && r.length > n && tx.every((b, i) => (r[i] & ~b & 0xff) === 0) && validReplyLength(r, n) !== null) {
    const at0 = validReplyLength(r, 0);
    if (at0 === null || at0 <= n) return { echo: true, distorted: true, reply: r.slice(n) };
  }
  return { echo: false, distorted: false, reply: r };
}

/** kline.session.ecm_id_extraction → 10 hex chars or null */
export function ecmIdFrom(raw) {
  let diag = null;
  const id = (a, b) => toHex(raw.slice(a, b)).replace(/ /g, '');
  for (let i = 0; i < raw.length; i++) {
    if (raw[i] !== 0x02) continue;
    if (i + 11 <= raw.length && raw[i + 1] === 0x0b && raw[i + 2] === 0x72 && raw[i + 3] === 0 &&
        raw[i + 4] === 0 && sum8(raw, i, 11) === 0) return id(i + 5, i + 10);
    if (diag === null && i + 15 <= raw.length && raw[i + 1] === 0x0f && raw[i + 2] === 0x71 &&
        raw[i + 3] === 0 && sum8(raw, i, 15) === 0) diag = id(i + 4, i + 9);
  }
  return diag;
}

/** live.reply_extraction → data bytes or null */
export function extractData(R, request, headerLen, dataLen) {
  for (let i = R.length - 4; i >= 0; i--) {
    if (R[i] !== 0x02 || R[i + 2] !== request[2] || R[i + 3] !== request[3]) continue;
    const L = R[i + 1];
    if (L < headerLen + 1 || i + L > R.length) continue;
    if (sum8(R, i, L) !== 0) continue;
    const data = R.slice(i + headerLen, i + L - 1);
    return data.length >= dataLen ? data : null;
  }
  return null;
}

export const normalizeEcmId = (s) => s.replace(/\s+/g, '').toUpperCase();
/** Null, empty, or whitespace-only is unknown (live.value_rule.chain). */
const knownEcmId = (ecmId) => {
  if (ecmId == null) return null;
  const id = String(ecmId).trim();
  return id === '' ? null : id;
};
const readRaw = (d, off, w) => {
  let raw = 0;
  for (let i = 0; i < w; i++) raw = raw * 256 + d[off + i];
  return raw;
};

/** @returns {object[]} the profiles in the bundled spec */
export const profiles = () => SPEC.live.profiles;
export const profileById = (id) => SPEC.live.profiles.find((p) => p.id === id) ?? null;

function ruleHolds(r, data) {
  const d = data[r.table];
  if (!d || r.offset + r.width > d.length) return false;
  const raw = readRaw(d, r.offset, r.width);
  if (r.eq !== undefined && raw !== r.eq) return false;
  if (r.ne !== undefined && raw === r.ne) return false;
  return true;
}
const activeRules = (p, v2) => (v2 && p.match_v2 ? p.match_v2 : p.match);

/** live.detection.pinned_profiles: a profile with `ecm` pins. */
export const isPinnedProfile = (p) => p.ecm != null;
export const pinnedTo = (p, ecmId) => {
  if (!p.ecm) return true;
  return ecmId != null && ecmId !== '' && p.ecm.map(normalizeEcmId).includes(normalizeEcmId(ecmId));
};

/** live.detection.rule_test over the active rule list (+ primary_empty). */
export function profileMatches(p, data, matchV2 = false) {
  if (p.primary_empty) {
    const d = data[p.primary];
    if (!d || d.length) return false;
  }
  return activeRules(p, matchV2).every((r) => ruleHolds(r, data));
}
const matchedOnlyByV2 = (p, data, v2) =>
  !!(v2 && p.match_v2) && profileMatches(p, data, true) && !p.match.every((r) => ruleHolds(r, data));

function readSource(s, data, prov) {
  const d = data[s.table];
  if (!d || s.offset + s.width > d.length) return { status: 'absent', prov };
  const raw = readRaw(d, s.offset, s.width);
  if (s.null_if.includes(raw)) return { status: 'absent', prov };
  let v = raw * s.scale + s.add;
  if (s.range && (v < s.range[0] || v > s.range[1])) return { status: 'invalid', prov };
  if (s.clamp) v = Math.min(Math.max(v, s.clamp[0]), s.clamp[1]);
  return { status: 'ok', value: v, prov, source: s.table };
}

/** live.value_rule (+ chain, prov_rule). data = { tableId: number[] } */
export function decodeLive(p, data, { ecmId = null, matchV2 = false } = {}) {
  const forced = new Set(matchV2 && matchedOnlyByV2(p, data, true) ? (p.v2_provisional ?? []) : []);
  const out = {};
  for (const f of p.fields) {
    const fz = forced.has(f.key);
    let got = null, invalid = false;
    for (const s of f.sources) {
      // ecm allow-list / ecm_not deny-list. Null, empty, or whitespace-only is unknown and skips both.
      const id = knownEcmId(ecmId);
      if (s.ecm && (id === null || !s.ecm.map(normalizeEcmId).includes(normalizeEcmId(id)))) continue;
      if (s.ecm_not && (id === null || s.ecm_not.map(normalizeEcmId).includes(normalizeEcmId(id)))) continue;
      const r = readSource(s, data, fz ? 'provisional' : s.prov);
      if (r.status === 'absent') continue;
      if (r.status === 'invalid' && s.range_skip) continue;
      if (r.status === 'invalid') { invalid = true; break; }
      if (got === null) { got = r; if (f.agree === undefined) break; }
      else if (Math.abs(r.value - got.value) > f.agree) { invalid = true; break; }
    }
    const prov = fz ? 'provisional' : f.sources[0].prov;
    out[f.key] = invalid ? { status: 'invalid', prov } : got ?? { status: 'absent', prov };
  }
  return out;
}

/** live.detection.range_score */
function rangeScore(p, data, v2) {
  const r = Object.values(decodeLive(p, data, { matchV2: v2 })).filter((x) => x.status !== 'absent');
  return r.length ? r.filter((x) => x.status === 'ok').length / r.length : 0;
}

/** live.detection.maker_hint */
/**
 * Engine state from decoded live fields (same rule as the smongrot app):
 * injector 0 ms AND ignition 0 deg = 'off' (rpm/temperature are then
 * meaningless: a Keihin box reports ~17,500 rpm and -30 degC with the engine
 * off); anything else = 'running'; either field not 'ok' = 'unknown'.
 */
export function engineState(fields) {
  const inj = fields?.inj_ms, ign = fields?.ign;
  if (inj?.status !== 'ok' || ign?.status !== 'ok') return 'unknown';
  return inj.value === 0 && ign.value === 0 ? 'off' : 'running';
}

export function makerForPartCode(partCode) {
  if (!partCode) return null;
  if (partCode.startsWith('38770-')) return 'keihin';
  if (partCode.startsWith('30400-')) return 'shindengen';
  return null;
}

/** Probe tables in order: [{table, def}] (live.detection.probe_request_source;
 *  a pinned profile's table is never the probe request). */
export function probeTables() {
  const out = [];
  for (const want of SPEC.live.detection.probe_table_order) {
    const p = SPEC.live.profiles.find((x) => !isPinnedProfile(x) && fromHex(x.tables[x.primary].request)[3] === want);
    if (p) out.push({ table: want, def: p.tables[p.primary] });
  }
  return out;
}

/** Profiles pinned (`ecm`) to a known ECM-ID, in file order (live.detection
 *  step 3: only after every probe table failed; never an unknown ECM-ID). */
export const pinnedProfiles = (ecmId) =>
  (ecmId == null || ecmId === '') ? [] : SPEC.live.profiles.filter((p) => isPinnedProfile(p) && pinnedTo(p, ecmId));

/** live.detection steps 2–5 for one answering table. */
export function chooseProfile(table, data, { makerHint = null, matchV2 = false, ecmId = null } = {}) {
  const onTable = SPEC.live.profiles.filter((p) => fromHex(p.tables[p.primary].request)[3] === table);
  const mismatch = (p) => makerHint !== null && p.maker !== null && p.maker !== makerHint;
  const ok = (p, d) => pinnedTo(p, ecmId) && profileMatches(p, d, matchV2) && !(matchedOnlyByV2(p, d, matchV2) && mismatch(p));
  const cands = onTable.filter((p) => !p.generic && ok(p, { [p.primary]: data }))
    .map((p, i) => ({ p, i, n: activeRules(p, matchV2).length, s: rangeScore(p, { [p.primary]: data }, matchV2) }))
    .sort((a, b) => b.n - a.n || b.s - a.s || a.i - b.i);
  if (cands.length) return { profile: cands[0].p, method: 'probed', mismatch: mismatch(cands[0].p) };
  const g = onTable.find((p) => p.generic);
  return g ? { profile: g, method: 'generic', mismatch: false } : null;
}

/** dtc.payload_extraction */
export function dtcPayloadOf(R, sub = null) {
  for (let i = R.length - 5; i >= 0; i--) {
    if (R[i] !== 0x02 || R[i + 2] !== 0x74) continue;
    if (sub !== null && R[i + 3] !== sub) continue;
    const L = R[i + 1];
    if (L < 6 || i + L > R.length || sum8(R, i, L) !== 0) continue;
    return R.slice(i + 4, i + L - 1);
  }
  return null;
}

/** dtc.payload_decode → labels or null (unreadable). Lead byte = more-pages
 * flag: 0x00 last page, 0x01 more pages follow (bench 2026-11-14). */
export function decodeDtcPayload(pl) {
  if (pl.length === 0 || pl.length % 2 === 0 || (pl[0] !== 0 && pl[0] !== 1)) return null;
  const out = [];
  for (let i = 1; i + 1 < pl.length; i += 2) {
    const c = pl[i], s = pl[i + 1];
    if (c === 0 && s === 0) continue;
    if (c === 0 || s === 0) return null;
    if (!out.includes(`${c}-${s}`)) out.push(`${c}-${s}`);
  }
  return out;
}

/** dtc.read_decode */
export function decodeDtcReplies(replies, subs = null) {
  if (replies.length === 0 || (subs !== null && subs.length !== replies.length)) return null;
  const out = [];
  for (let k = 0; k < replies.length; k++) {
    const pl = dtcPayloadOf(replies[k], subs ? subs[k] : null);
    const codes = pl === null ? null : decodeDtcPayload(pl);
    if (codes === null) return null;
    for (const c of codes) if (!out.includes(c)) out.push(c);
  }
  return out;
}

/** dtc.codes: meaning for a label like "7-1" (or null). */
export function describeDtc(label) {
  const [c, s] = label.split('-').map(Number);
  const e = SPEC.dtc.codes.list.find((x) => x.code === c);
  if (!e) return null;
  const vs = SPEC.dtc.codes.voltage_split;
  const tail = vs.codes.includes(c) ? (s === 1 ? `, ${vs.sub_1}` : s === 2 ? `, ${vs.sub_2}` : '') : '';
  return {
    meaning: e.meaning_en + tail,
    critical: SPEC.dtc.codes.critical.codes.includes(c),
    benchConfirmed: SPEC.dtc.codes.bench_confirmed.includes(label),
  };
}
