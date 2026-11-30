import assert from 'node:assert/strict';
import {test} from 'node:test';
import {readFile} from 'node:fs/promises';
import {preflightDatabase, resizeDatabase} from '../../../scripts/performance-tests/nft-rds-resize.mjs';
import {formatSafeError} from '../../../scripts/performance-tests/nft-shared.mjs';

function fixture() {
  const calls = [];
  const state = {runId: '123-1', writersStopped: true};
  let instance = {
    DBInstanceIdentifier: 'nft-database', DBInstanceStatus: 'available',
    DBInstanceClass: 'db.t4g.small', PendingModifiedValues: {},
    StorageType: 'gp3', AllocatedStorage: 100, MaxAllocatedStorage: 500,
  };
  const deps = {
    state, calls,
    persist: async () => calls.push(['persist', structuredClone(state)]),
    checkpoint: async () => calls.push(['checkpoint', structuredClone(state)]),
    sleep: async () => {}, now: () => 0, timeoutMs: 1, pollMs: 1,
    aws: async (service, operation, input) => {
      calls.push([service, operation, structuredClone(input)]);
      if (operation === 'get-caller-identity') return {Account: '448120078528'};
      if (operation === 'describe-db-instances') return {DBInstances: [structuredClone(instance)]};
      if (operation === 'modify-db-instance') instance = {...instance, DBInstanceClass: input.DBInstanceClass};
      return {};
    },
    setInstance: value => { instance = {...instance, ...value}; },
  };
  return deps;
}

test('preflight validates the live RDS baseline and storage without requiring stopped writers', async () => {
  const deps = fixture();
  deps.state.writersStopped = false;
  const stateBefore = structuredClone(deps.state);
  await preflightDatabase('123-1', deps);
  assert.deepEqual(deps.state, stateBefore);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

for (const [description, storage] of [
  ['a non-gp3 storage type', {StorageType: 'gp2'}],
  ['an allocation below the minimum', {AllocatedStorage: 99}],
  ['an allocation above the autoscaling cap', {AllocatedStorage: 501}],
  ['a different autoscaling cap', {MaxAllocatedStorage: 400}],
]) {
  test(`preflight rejects ${description} before any database modification`, async () => {
    const deps = fixture();
    deps.setInstance(storage);
    await assert.rejects(preflightDatabase('123-1', deps), /storage/i);
    assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
  });
}

test('resize checkpoints intent before modification and returns to the original class', async () => {
  const deps = fixture();
  await resizeDatabase('123-1', 'up', deps);
  assert.equal(deps.state.database.originalClass, 'db.t4g.small');
  assert.equal(deps.state.database.upComplete, true);
  assert.ok(deps.calls.findIndex(call => call[0] === 'checkpoint') <
    deps.calls.findIndex(call => call[1] === 'modify-db-instance'));
  await resizeDatabase('123-1', 'down', deps);
  assert.equal(deps.state.database.downComplete, true);
  assert.deepEqual(deps.calls.filter(call => call[1] === 'modify-db-instance').map(call => call[2].DBInstanceClass),
    ['db.m8g.2xlarge', 'db.t4g.small']);
});

test('refuses to resize when another modification is pending', async () => {
  const deps = fixture();
  deps.setInstance({PendingModifiedValues: {StorageType: 'gp2'}});
  await assert.rejects(resizeDatabase('123-1', 'up', deps), error => {
    assert.equal(formatSafeError(error), 'NFT database has pending modifications or is unavailable');
    return true;
  });
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('redacts unexpected errors during resize', async () => {
  const deps = fixture();
  deps.aws = async () => { throw new Error('private environment value'); };
  await assert.rejects(resizeDatabase('123-1', 'up', deps), error => {
    assert.equal(formatSafeError(error), 'Error details redacted');
    return true;
  });
});

test('refuses to modify an unexpected baseline or run without stopped writers', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceClass: 'db.r7g.large'});
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /baseline/i);
  deps.state.writersStopped = false;
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /writers/i);
});

test('refuses recovery with a conflicting class or run identity', async () => {
  const deps = fixture();
  await resizeDatabase('123-1', 'up', deps);
  deps.setInstance({DBInstanceClass: 'db.r7g.large'});
  await assert.rejects(resizeDatabase('123-1', 'down', deps), /unexpected/i);
  await assert.rejects(resizeDatabase('999-1', 'down', deps), /matching recovery state/i);
});

test('recognizes a completed resize when the modify response was lost', async () => {
  const deps = fixture();
  const originalAws = deps.aws;
  deps.aws = async (...args) => {
    const result = await originalAws(...args);
    if (args[1] === 'modify-db-instance') throw new Error('response lost');
    return result;
  };
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /response lost/);
  deps.aws = originalAws;
  await resizeDatabase('123-1', 'up', deps);
  assert.equal(deps.state.database.upComplete, true);
  assert.equal(deps.calls.filter(call => call[1] === 'modify-db-instance').length, 1);
});

test('times out without claiming resize completion', async () => {
  const deps = fixture();
  const originalAws = deps.aws;
  let time = 0;
  deps.now = () => time++;
  deps.aws = async (...args) => {
    if (args[1] === 'modify-db-instance') {
      deps.calls.push(['rds', 'modify-db-instance', args[2]]);
      deps.setInstance({DBInstanceStatus: 'modifying', PendingModifiedValues: {DBInstanceClass: 'db.m8g.2xlarge'}});
      return {};
    }
    return originalAws(...args);
  };
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /timeout/i);
  assert.equal(deps.state.database.upAttempted, true);
  assert.notEqual(deps.state.database.upComplete, true);
});

test('does not submit a resize after cancellation', async () => {
  const deps = fixture();
  deps.signal = AbortSignal.abort(new Error('cancelled'));
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /cancelled/);
  assert.equal(deps.state.database.upAttempted, true);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('workflow resizes around the performance run and restores services in order', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const check = workflow.indexOf('check-nft-infra-workflows.sh');
  const preflight = workflow.indexOf('nft-vpc-restore.mjs preflight-rds');
  const snapshot = workflow.indexOf('nft-vpc-restore.mjs snapshot-maintenance');
  const pause = workflow.indexOf('nft-vpc-restore.mjs pause-maintenance');
  const up = workflow.indexOf('nft-vpc-restore.mjs resize-up');
  const seed = workflow.indexOf('nft-vpc-restore.mjs run');
  const down = workflow.indexOf('nft-vpc-restore.mjs resize-down');
  const start = workflow.indexOf('nft-vpc-restore.mjs start-after-reset');
  const schedules = workflow.indexOf('nft-vpc-restore.mjs restore-maintenance');
  assert.ok(check >= 0 && check < preflight && preflight < snapshot && snapshot < pause && pause < up && up < seed);
  assert.ok(seed < down && down < start && start < schedules);
  const asyncJob = workflow.slice(workflow.indexOf('  restore-async-after-database-reset:'),
    workflow.indexOf('  restore-maintenance-schedules:'));
  assert.match(asyncJob, /needs\.resize-database-after-reset\.result == 'success'/);
});
