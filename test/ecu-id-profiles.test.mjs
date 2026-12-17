import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { findHondaEcmProfiles, normalizeHondaEcmId } from '../public/js/honda/ecu-id-profiles.js';
import { connect, openWebSerial } from '../public/vendor/smongrot-sdk/src/browser.js';

const catalog = JSON.parse(await readFile(new URL('../public/data/honda-ecu-id-profiles.json', import.meta.url), 'utf8'));
assert.equal(typeof connect, 'function');
assert.equal(typeof openWebSerial, 'function');
assert.equal(normalizeHondaEcmId(' 0103060f01 '), '0103060F01');
assert.equal(normalizeHondaEcmId('0103060F'), null);
assert.equal(findHondaEcmProfiles('0103060f01', catalog)[0].mcuType, 'V850');
assert.deepEqual(findHondaEcmProfiles('FFFFFFFFFF', catalog), []);
assert.match(catalog.safety, /does not select live-data decoding/i);
console.log(`Honda ECU ID catalog tests passed (${catalog.profiles.length} source records) ✓`);
