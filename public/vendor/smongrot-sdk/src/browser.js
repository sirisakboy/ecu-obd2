// Browser-only entry point for the pinned @smongrot/sdk dependency.
// Excludes Node adapters and optional peer dependencies from the browser graph.
export { connect, Session, DEFAULT_TIMING } from './session.js';
export { ChunkQueue, SmongrotError } from './transport.js';
export { openWebSerial } from './adapters/webserial.js';
export * as core from './core.js';
export { SPEC } from './core.js';
