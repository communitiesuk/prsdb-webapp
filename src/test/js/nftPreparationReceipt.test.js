import assert from 'node:assert/strict';
import {test} from 'node:test';
import {assessPreparationReport, preparationFailureReason, preparationReceipt} from '../../../scripts/performance-tests/nft-gatling.mjs';

test('diagnostic reasons expose only known safe parser failures', () => {
  assert.equal(preparationFailureReason(new Error('Invalid Gatling request timestamps'), 'invalid_report'),
    'invalid_gatling_request_timestamps');
  assert.equal(preparationFailureReason(new Error('unsafe URL with token'), 'invalid_report'), 'invalid_report');
  assert.equal(preparationFailureReason({code: 'ENOENT'}, 'invalid_report'), 'report_missing');
});

test('preparation receipts distinguish known counts from unavailable HTTP diagnostics', () => {
  const receipt = preparationReceipt({
    runId: '123', attempt: '1', launchId: 'test-launch', contractId: 'digest', stage: 'prepareRampTeam',
    startedAt: 0, endedAt: 1000, expected: 2, completed: 1, outcome: 'failed', reason: 'completion_count_mismatch',
  });
  assert.equal(receipt.run_id, '123-1');
  assert.equal(receipt.contract_id, 'digest');
  assert.equal(receipt.launch_id, 'test-launch');
  assert.equal(receipt.reason, 'completion_count_mismatch');
  assert.equal(receipt.http_status, null);
  assert.equal(receipt.origin, null);
  assert.equal(receipt.path, null);
  assert.equal(receipt.correlation_id, null);
});

test('preparation receipts count successful final requests including the warmup', () => {
  const requests = [
    {name: 'Warm-up: Organisation team invite kept: members', success: true},
    {name: 'Organisation team invite kept: members', success: true},
    {name: 'Organisation team invite kept: members', success: false},
  ];
  assert.deepEqual(assessPreparationReport('prepareRampTeam', requests, 3), {expected: 3, completed: 2});
});

test('preparation receipts do not count unrelated or failed final requests', () => {
  const requests = [
    {name: 'Prepare access delegation: Letting agent: delegated property details', success: true},
    {name: 'Prepare access delegation: Letting agent: delegation confirmation', success: true},
    {name: 'Warm-up: Prepare access delegation: Letting agent: delegated property details', success: false},
  ];
  assert.deepEqual(assessPreparationReport('prepareRampAgents', requests, 2), {expected: 2, completed: 1});
  assert.throws(() => assessPreparationReport('unexpected', requests, 2));
});
