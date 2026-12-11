import assert from 'node:assert/strict';
import {test} from 'node:test';
import {selectMatchedFixtures} from '../../../scripts/performance-tests/nft-spike-fixtures.mjs';

test('spike preparation selects unique same-run fixture identities', () => {
  const prepared = [{subject: 'a', id: 1}, {subject: 'b', id: 2}];
  const current = [{subject: 'b', id: 2, token: 'two'}, {subject: 'a', id: 1, token: 'one'}];
  assert.deepEqual(selectMatchedFixtures(prepared, current, ['subject', 'id'], 2, ['subject', 'id', 'token']),
    [current[1], current[0]]);
  for (const bad of [
    [current[0], {...current[0]}],
    [current[0], {...current[1], token: 'two'}],
    [current[0]],
  ]) {
    assert.throws(() => selectMatchedFixtures(prepared, bad, ['subject', 'id'], 2, ['subject', 'id', 'token']));
  }
});
