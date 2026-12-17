import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { findHondaEcmProfiles, normalizeHondaEcmId, resolveHondaEcmProfile } from '../public/js/honda/ecu-id-profiles.js';

test('normalizes only exact ten-digit hexadecimal Honda IDs', () => {
  assert.equal(normalizeHondaEcmId(' 01 02 45 0F 01 '), '0102450F01');
  assert.equal(normalizeHondaEcmId('0102450F0Z'), null);
  assert.equal(normalizeHondaEcmId('1234'), null);
});

test('ECM catalog exact match preserves ambiguity and never grants write capability', async () => {
  const catalog = JSON.parse(await readFile(new URL('../public/data/honda-ecu-id-profiles.json', import.meta.url)));
  const result = resolveHondaEcmProfile('0102450F01', catalog);
  assert.equal(result.status, 'ambiguous');
  assert.equal(result.metadata, null);
  assert.deepEqual(result.capabilities, ['identify_metadata']);
  assert.ok(findHondaEcmProfiles('0102450F01', catalog).length > 1);
  assert.equal(resolveHondaEcmProfile('FFFFFFFFFF', catalog).status, 'unknown');
  assert.equal(resolveHondaEcmProfile('0101320671', catalog).status, 'ambiguous');
});
