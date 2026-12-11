import assert from 'node:assert/strict';
import {test} from 'node:test';
import {classifySpikeResult} from '../../../scripts/performance-tests/nft-spike-result.mjs';

const good = {
  preparation: 'complete', started: 'true', rate: 'met', runtime: 'success',
  performance: 'success', correctness: 'success', recoveryRuntime: 'success', recoveryRequired: 'true', reset: 'success',
  app: 'success', qa: 'success', worker: 'success', schedules: 'success', recoveryAlert: 'skipped',
};

test('reports independent setup and recovery failures together', () => {
  assert.deepEqual(classifySpikeResult({...good, preparation: 'failed', started: 'false',
    reset: 'failure', app: 'skipped', qa: 'skipped', worker: 'skipped', schedules: 'skipped'}).labels,
  ['preparation_failed', 'recovery_failed']);
});

test('separates invalid load, runtime failures and unknown attribution without inventing a cause', () => {
  assert.deepEqual(classifySpikeResult({...good, rate: 'below', runtime: 'failure'}).labels,
    ['runtime_or_performance_failure', 'load_invalid_or_insufficient', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, rate: 'indeterminate', runtime: 'unknown'}).labels,
    ['load_invalid_or_insufficient', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, recoveryRuntime: 'failure'}).labels,
    ['runtime_or_performance_failure', 'inconclusive_attribution']);
});

test('a prepared run which never starts load is not reported as successful', () => {
  assert.deepEqual(classifySpikeResult({...good, started: 'false'}).labels, ['load_not_started']);
  assert.deepEqual(classifySpikeResult({...good, started: 'unknown'}).labels, ['inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, started: 'unknown', runtime: 'failure'}).labels,
    ['runtime_or_performance_failure', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, started: 'unknown', correctness: 'failure'}).labels,
    ['functional_failure', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, started: 'unknown', rate: 'indeterminate'}).labels,
    ['load_invalid_or_insufficient', 'inconclusive_attribution']);
});

test('failure to restore app or worker is a recovery failure even if schedules and reset succeed', () => {
  for (const field of ['app', 'qa', 'worker']) {
    assert.deepEqual(classifySpikeResult({...good, [field]: 'failure'}).labels, ['recovery_failed']);
  }
});

test('does not imply recovery completed when the required outcome is missing or cancelled', () => {
  assert.deepEqual(classifySpikeResult({...good, app: 'skipped'}).labels, ['recovery_failed']);
  assert.deepEqual(classifySpikeResult({...good, preparation: 'failed', started: 'unknown',
    recoveryRequired: 'unknown', reset: 'skipped', app: 'skipped', qa: 'skipped', worker: 'skipped', schedules: 'skipped'}).labels,
  ['preparation_failed', 'inconclusive_attribution']);
});

test('reports a post-load correctness failure independently of rate and runtime', () => {
  assert.deepEqual(classifySpikeResult({...good, performance: 'failure', correctness: 'failure'}).labels,
    ['functional_failure', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, performance: 'failure', correctness: 'unknown'}).labels,
    ['unattributed_performance_failure', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult({...good, performance: 'failure'}).labels,
    ['unattributed_performance_failure', 'inconclusive_attribution']);
  assert.deepEqual(classifySpikeResult(good).labels, []);
});
