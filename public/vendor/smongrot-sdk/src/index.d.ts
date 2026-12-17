// Types for @smongrot/sdk (level 1, read-only).

export interface Transport {
  /** Write raw bytes to the K-Line (10400 8N1). */
  write(bytes: Uint8Array): Promise<void>;
  /** Next received chunk, or null if nothing arrives within timeoutMs. */
  read(timeoutMs: number): Promise<Uint8Array | null>;
  /** Drop bytes received so far. Called before every request. */
  flush?(): Promise<void>;
  /** Atomic wake pulse (LOW for lowMs) timed on the adapter. Preferred. */
  wake?(lowMs: number): Promise<void>;
  /** Fallback wake: drive the line LOW (true) / release (false). */
  setBreak?(on: boolean): Promise<void>;
  close?(): Promise<void>;
}

export interface ModelInfo {
  /** Model name. From the API it may be Thai and has no year. */
  model?: string;
  /** Full part number, e.g. "38770-...". */
  partCode?: string;
  maker?: 'keihin' | 'shindengen';
  /** Set by smongrotApi: ECM-ID echoed by the API (10 hex). */
  ecmId?: string;
  /** Set by smongrotApi: full part code, e.g. "38770-K03-H01" (also copied to partCode). */
  ecuCode?: string;
  /** Set by smongrotApi: suggested live profile id, often absent; live() detects the profile anyway. */
  liveProfile?: string;
  /** Set by smongrotApi: true if this ECM-ID was confirmed on a real box. */
  verified?: boolean;
}

export interface ApiOptions {
  /** Your API key (free). Sent as `Authorization: Bearer <key>`. */
  apiKey: string;
  /** Must be https:// (http://localhost / http://127.0.0.1 are allowed for tests). Default https://api.smongrot.com/v1 */
  baseUrl?: string;
  /** Inject a fetch (tests, old runtimes). Default: global fetch. */
  fetch?: (url: string, init?: any) => Promise<{ ok: boolean; status: number; json(): Promise<any> }>;
  /** Request timeout. Default 5000 ms. */
  timeoutMs?: number;
  /** Called with a SmongrotError (API_UNAUTHORIZED, API_RATE_LIMITED, API_NETWORK, API_ERROR, API_BAD_RESPONSE, API_BAD_INPUT) when a lookup gives null for a reason other than "unknown ECU". */
  onError?: (e: SmongrotError) => void;
}

export interface SmongrotApi {
  readonly baseUrl: string;
  /** ECM-ID → ModelInfo, or null (unknown ECU, bad key, no network). Never throws. */
  lookupModel(ecmId: string): Promise<ModelInfo | null>;
}

export interface Timing {
  wakeLowMs: number; wakeIdleMs: number; wakeTries: number;
  commandQuietMs: number; commandTimeoutMs: number; tableQuietMs: number; tableTimeoutMs: number;
  ecmIdTries: number; ecmIdGapMs: number; dtcGapMs: number;
  liveTickUnitMs: number; liveTargetTickMs: number; liveMinGapMs: number;
}

export interface ConnectOptions {
  /** Detection flag live_temp_v2 (spec/live.json detection.match_v2). Default false. */
  matchV2?: boolean;
  /** 'keihin' | 'shindengen' if known from the part code. */
  makerHint?: 'keihin' | 'shindengen';
  /** Optional hook: ECM-ID (10 hex) → model info. Use smongrotApi({ apiKey }).lookupModel, or your own. The session itself never calls a network. */
  lookupModel?: (ecmId: string) => Promise<ModelInfo | null> | ModelInfo | null;
  timing?: Partial<Timing>;
  sleep?: (ms: number) => Promise<void>;
  now?: () => number;
}

export type Prov = 'bench' | 'field' | 'reference' | 'provisional';
export interface Reading { status: 'ok' | 'absent' | 'invalid'; value?: number; prov: Prov; source?: string }
/** 'off' = injector 0 and ignition 0 (rpm/temperature are then not real); 'unknown' = those fields not read. */
export type EngineState = 'running' | 'off' | 'unknown';
export interface LiveFrame { at: number; profile: string; primaryOk: boolean; match: boolean; engine: EngineState; fields: Record<string, Reading> }
export interface LiveOptions { profile?: string; signal?: AbortSignal; onFrame?: (f: LiveFrame) => void }
export interface Identity { ecmId: string | null; ecmIdBytes: number[] | null; source: 'id_frame' | 'start_diag' | null; model: ModelInfo | null }
export interface Detected { profile: string; method: 'probed' | 'generic' | 'pinned'; mismatch: boolean }
export interface DtcCode { label: string; meaning: string | null; critical: boolean; benchConfirmed: boolean }
export interface DtcResult {
  beta: true; status: 'beta';
  outcome: 'faults' | 'clean' | 'unreadable' | 'failed';
  /** Why the codes could not be given: 'no_reply' (failed), 'maker_unknown' (box answered with data but its maker is
   *  not known — pass an API key via smongrotApi, or dtc.read({ maker: 'keihin' }) if you know it), 'bad_payload'. Null otherwise. */
  reason: 'no_reply' | 'maker_unknown' | 'bad_payload' | null;
  maker: string | null; codes: DtcCode[]; replies: { sub: number; hex: string }[];
}

export declare const DEFAULT_TIMING: Readonly<Timing>;
export declare function connect(transport: Transport, opts?: ConnectOptions): Promise<Session>;
export declare class Session {
  readonly state: 'idle' | 'waking' | 'ready' | 'live' | 'closed';
  readonly dtc: { read(o?: { maker?: string }): Promise<DtcResult> };
  identify(): Promise<Identity>;
  detect(): Promise<Detected | null>;
  live(o?: LiveOptions): AsyncGenerator<LiveFrame, void, unknown>;
  close(): Promise<void>;
}
export declare class SmongrotError extends Error { code: string }
export declare class ChunkQueue { push(c: ArrayLike<number>): void; clear(): void; close(): void; read(ms: number): Promise<Uint8Array | null> }
export declare class FakeEcuTransport implements Transport {
  constructor(o?: { replies?: Record<string, string | null | ((tx: number[]) => string | null)>; raw?: Record<string, string>; bench?: boolean; echo?: boolean; chunkSize?: number });
  writes: string[]; badChecksumWrites: string[]; wakes: number[];
  write(b: Uint8Array): Promise<void>; read(ms: number): Promise<Uint8Array | null>;
  flush(): Promise<void>; wake(ms: number): Promise<void>; close(): Promise<void>;
}
export declare const DEFAULT_API_BASE: string;
/** Model lookup through the smongrot API. Throws NO_API_KEY if apiKey is empty. */
export declare function smongrotApi(opts: ApiOptions): SmongrotApi;
export declare function modelInfoFromApi(data: unknown): ModelInfo | null;
export declare const BENCH_SESSION: Readonly<Record<string, string | null>>;
export declare function openWebSerial(port: unknown): Promise<Transport>;
export declare function fromDuplex(stream: unknown, o?: { setBreak?: (on: boolean) => Promise<void>; wake?: (ms: number) => Promise<void>; closeStream?: boolean }): Transport;
/** Node: wrap a `serialport` SerialPort (10400 8N1; opened if needed). Wake = break via port.set({ brk }). */
export declare function fromSerialPort(port: unknown, o?: { wake?: (ms: number) => Promise<void>; closeStream?: boolean }): Promise<Transport>;
export declare const SPEC: { kline: any; live: any; dtc: any };
export declare const core: {
  fromHex(s: string): number[]; toHex(b: ArrayLike<number>): string;
  checksum(body: ArrayLike<number>): number; isValidFrame(f: ArrayLike<number>): boolean;
  peelEcho(raw: ArrayLike<number>, tx: number[]): { echo: boolean; distorted: boolean; reply: number[] };
  ecmIdFrom(raw: number[]): string | null;
  extractData(r: number[], request: number[], headerLen: number, dataLen: number): number[] | null;
  decodeLive(profile: any, data: Record<string, number[]>, o?: { ecmId?: string | null; matchV2?: boolean }): Record<string, Reading>;
  engineState(fields: Record<string, Reading>): EngineState;
  decodeDtcReplies(replies: number[][], subs?: number[] | null): string[] | null;
  decodeDtcPayload(p: number[]): string[] | null;
  describeDtc(label: string): { meaning: string; critical: boolean; benchConfirmed: boolean } | null;
  profileById(id: string): any; makerForPartCode(p?: string | null): 'keihin' | 'shindengen' | null;
  [k: string]: any;
};
