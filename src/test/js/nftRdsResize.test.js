import assert from 'node:assert/strict';
import {test} from 'node:test';
import {chmod, mkdtemp, readFile, rm, writeFile} from 'node:fs/promises';
import {spawnSync} from 'node:child_process';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';
import {preflightDatabase, resizeDatabase, withResizeTimeout} from '../../../scripts/performance-tests/nft-rds-resize.mjs';
import * as rds from '../../../scripts/performance-tests/nft-rds-resize.mjs';
import {formatSafeError} from '../../../scripts/performance-tests/nft-shared.mjs';

function fixture() {
  const calls = [];
  const state = {runId: '123-1', writersStopped: true, resizePreflightClass: 'db.t4g.small'};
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

test('enabled preflight records the class and rejects a subsequent change', async () => {
  const deps = fixture();
  delete deps.state.resizePreflightClass;
  await preflightDatabase('123-1', deps);
  assert.equal(deps.state.resizePreflightClass, 'db.t4g.small');
  assert.equal(deps.calls.at(-1)[0], 'persist');
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
  await assert.rejects(preflightDatabase('123-1', deps), /baseline changed/i);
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

test('an already large database stays large throughout preparation, recovery and retries', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
  delete deps.state.resizePreflightClass;
  await preflightDatabase('123-1', deps);
  await resizeDatabase('123-1', 'up', deps);
  await resizeDatabase('123-1', 'up', deps);
  assert.equal(deps.state.database.originalClass, 'db.m8g.2xlarge');
  assert.equal(deps.state.database.upComplete, true);
  await resizeDatabase('123-1', 'down', deps);
  await resizeDatabase('123-1', 'down', deps);
  assert.equal(deps.state.database.downComplete, true);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
  assert.ok(deps.calls.some(call => call[0] === 'checkpoint' && call[1].database?.originalClass === 'db.m8g.2xlarge'));
});

for (const [description, change] of [
  ['a changed class', deps => deps.setInstance({DBInstanceClass: 'db.t4g.small'})],
  ['a pending downsize', deps => deps.setInstance({PendingModifiedValues: {DBInstanceClass: 'db.t4g.small'}})],
  ['an unavailable database', deps => deps.setInstance({DBInstanceStatus: 'modifying'})],
  ['an incomplete preparation', deps => { delete deps.state.database.upComplete; }],
]) {
  test(`large database recovery rejects ${description} without modifying RDS`, async () => {
    const deps = fixture();
    deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
    delete deps.state.resizePreflightClass;
    await preflightDatabase('123-1', deps);
    await resizeDatabase('123-1', 'up', deps);
    change(deps);
    await assert.rejects(resizeDatabase('123-1', 'down', deps));
    assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
  });
}

test('enabled preflight rejects unexpected classes and a pending downsize from large', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceClass: 'db.r7g.large'});
  await assert.rejects(preflightDatabase('123-1', deps), /baseline/i);
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge', PendingModifiedValues: {DBInstanceClass: 'db.t4g.small'}});
  await assert.rejects(preflightDatabase('123-1', deps), /pending modifications/i);
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /pending modifications/i);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('resize refuses a class changed since preflight', async () => {
  const deps = fixture();
  await preflightDatabase('123-1', deps);
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /baseline/i);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('large preparation refuses missing preflight or a corrupt prior attempt', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
  delete deps.state.resizePreflightClass;
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /baseline recovery state/i);
  await preflightDatabase('123-1', deps);
  deps.state.database = {upAttempted: true};
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /baseline recovery state/i);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('preflight and both resizes complete during storage optimisation', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceStatus: 'storage-optimization'});
  await preflightDatabase('123-1', deps);
  await resizeDatabase('123-1', 'up', deps);
  await resizeDatabase('123-1', 'down', deps);
  assert.equal(deps.state.database.upComplete, true);
  assert.equal(deps.state.database.downComplete, true);
  assert.deepEqual(deps.calls.filter(call => call[1] === 'modify-db-instance').map(call => call[2].DBInstanceClass),
    ['db.m8g.2xlarge', 'db.t4g.small']);
});

for (const status of ['modifying', 'stopped', undefined]) {
  test(`preflight and resize reject DB status ${String(status)}`, async () => {
    const deps = fixture();
    deps.setInstance({DBInstanceStatus: status});
    await assert.rejects(preflightDatabase('123-1', deps), /unavailable/i);
    await assert.rejects(resizeDatabase('123-1', 'up', deps), /unavailable/i);
    assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
  });
}

test('storage optimisation does not permit unrelated pending changes', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceStatus: 'storage-optimization', PendingModifiedValues: {StorageType: 'gp2'}});
  await assert.rejects(preflightDatabase('123-1', deps), /pending modifications/i);
  await assert.rejects(resizeDatabase('123-1', 'up', deps), /pending modifications/i);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('observation identifies optimisation and treats uncertain states as unknown', async () => {
  for (const [status, operation, expected] of [
    ['storage-optimization', undefined, 'observed'],
    ['available', 'Optimizing', 'observed'],
    ['available', undefined, 'not-observed'],
    ['available', 'Initializing', 'unknown'],
    ['available', 'unrecognized', 'unknown'],
    ['modifying', undefined, 'unknown'],
    [undefined, undefined, 'unknown'],
  ]) {
    const deps = fixture();
    deps.setInstance({DBInstanceStatus: status, StorageOperationStatus: operation});
    const observation = await rds.observeStorageOptimization(deps);
    assert.equal(observation.status, expected);
    assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
  }
});

test('observation reports an unreadable or wrong database as unknown without leaking errors', async () => {
  const deps = fixture();
  deps.aws = async () => { throw new Error('private environment value'); };
  const failed = await rds.observeStorageOptimization(deps);
  assert.equal(failed.status, 'unknown');
  assert.doesNotMatch(failed.error, /private environment value/);

  const wrongDb = fixture();
  wrongDb.setInstance({DBInstanceIdentifier: 'other-database'});
  const mismatch = await rds.observeStorageOptimization(wrongDb);
  assert.equal(mismatch.status, 'unknown');
  assert.match(mismatch.error, /Unexpected NFT database identity/);
});

test('summary reports both boundaries and never treats failed observations as clear', () => {
  const summary = rds.storageOptimizationSummary(
    {outcome: 'success', status: 'observed'}, {outcome: 'success', status: 'not-observed'},
  );
  assert.match(summary, /Start: observed/);
  assert.match(summary, /End: not observed at boundary/);
  assert.match(summary, /between.*snapshots/i);
  for (const boundary of [
    {outcome: 'failure', status: 'not-observed'}, {outcome: 'skipped', status: ''},
    {outcome: 'success', status: 'unknown'}, {outcome: 'success', status: 'unexpected'},
  ]) {
    assert.match(rds.storageOptimizationSummary(boundary, boundary), /Start: unknown[\s\S]*End: unknown/);
  }
});

test('observation and summary commands report mocked RDS results', async t => {
  const dir = await mkdtemp(join(tmpdir(), 'nft-rds-observation-'));
  t.after(() => rm(dir, {recursive: true, force: true}));
  const aws = join(dir, 'aws');
  await writeFile(aws, `#!/bin/sh
if [ "$1" != "rds" ] || [ "$2" != "describe-db-instances" ]; then exit 1; fi
if [ "$MOCK_FAIL" = "true" ]; then echo "private mock error" >&2; exit 1; fi
printf '%s' "$MOCK_RESPONSE"
`);
  await chmod(aws, 0o755);
  const script = fileURLToPath(new URL('../../../scripts/performance-tests/nft-rds-resize.mjs', import.meta.url));
  const output = join(dir, 'output');
  const summary = join(dir, 'summary');
  const env = {
    ...process.env, PATH: dir, GITHUB_OUTPUT: output, GITHUB_STEP_SUMMARY: summary,
    MOCK_RESPONSE: JSON.stringify({DBInstances: [{DBInstanceIdentifier: 'nft-database', DBInstanceStatus: 'storage-optimization'}]}),
  };
  const observed = spawnSync(process.execPath, [script, 'observe'], {env, encoding: 'utf8'});
  assert.equal(observed.status, 0, observed.stderr);
  assert.equal(await readFile(output, 'utf8'), 'status=observed\n');

  const unknown = spawnSync(process.execPath, [script, 'observe'], {
    env: {...env, MOCK_FAIL: 'true'}, encoding: 'utf8',
  });
  assert.equal(unknown.status, 0);
  assert.match(unknown.stderr, /::warning::.*unknown/);
  assert.doesNotMatch(unknown.stderr, /private mock error/);
  assert.match(await readFile(output, 'utf8'), /status=unknown/);

  const rendered = spawnSync(process.execPath, [script, 'summary'], {
    env: {...env, RDS_START_OUTCOME: 'success', RDS_START_STATUS: 'observed', RDS_END_OUTCOME: 'failure'},
    encoding: 'utf8',
  });
  assert.equal(rendered.status, 0, rendered.stderr);
  assert.match(await readFile(summary, 'utf8'), /Start: observed[\s\S]*End: unknown/);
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

for (const [completionMs, succeeds] of [[41 * 60000, true], [51 * 60000, false]]) {
  test(`resize timeout handles completion after ${completionMs / 60000} minutes`, async () => {
    const deps = fixture();
    const originalAws = deps.aws;
    let time = 0;
    let modified = false;
    deps.now = () => time;
    deps.sleep = async ms => { time += ms; };
    deps.pollMs = 60000;
    deps.timeoutMs = 1800000;
    deps.aws = async (...args) => {
      if (args[1] === 'modify-db-instance') {
        modified = true;
        deps.setInstance({DBInstanceStatus: 'modifying', PendingModifiedValues: {DBInstanceClass: 'db.m8g.2xlarge'}});
        return {};
      }
      if (args[1] === 'describe-db-instances' && modified && time >= completionMs) {
        deps.setInstance({DBInstanceStatus: 'available', DBInstanceClass: 'db.m8g.2xlarge', PendingModifiedValues: {}});
      }
      return originalAws(...args);
    };

    const resize = resizeDatabase('123-1', 'up', withResizeTimeout(deps));
    if (succeeds) {
      await resize;
      assert.equal(deps.state.database.upComplete, true);
      assert.equal(time, completionMs);
    } else {
      await assert.rejects(resize, /timeout/i);
      assert.equal(time, 50 * 60000);
      assert.notEqual(deps.state.database.upComplete, true);
    }
    assert.equal(deps.timeoutMs, 1800000);
  });
}

test('both workflow resize commands use the resize-specific timeout', async () => {
  const script = await readFile(new URL('../../../scripts/performance-tests/nft-vpc-restore.mjs', import.meta.url), 'utf8');
  assert.match(script, /resizeDatabase\(config\.runId, 'up', withResizeTimeout\(deps\)\)/);
  assert.match(script, /resizeDatabase\(config\.runId, 'down', withResizeTimeout\(deps\)\)/);
  assert.match(script, /timeoutMs: 1800000/);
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

test('workflow observes RDS around Gatling without gating recovery', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const job = workflow.slice(workflow.indexOf('  performance-tests:'), workflow.indexOf('  stop-writers-for-reset:'));
  const start = job.indexOf('name: Observe RDS storage optimisation before Gatling');
  const basic = job.indexOf('name: Run basic Gatling journeys');
  const last = job.indexOf('name: Summarise journey outcomes');
  const refresh = job.indexOf('name: Refresh credentials for private recovery checkpoint');
  const end = job.indexOf('name: Observe RDS storage optimisation after Gatling');
  const summary = job.indexOf('name: Summarise NFT storage optimisation status');
  assert.ok(start >= 0 && start < basic && basic < last && last < refresh && refresh < end && end < summary);
  assert.match(job.slice(start, basic), /continue-on-error: true/);
  assert.match(job.slice(start, basic), /nft-rds-resize\.mjs observe/);
  assert.match(job.slice(end, summary), /if:\s*always\(\)/);
  assert.match(job.slice(end, summary), /continue-on-error: true/);
  assert.match(job.slice(end, summary), /nft-rds-resize\.mjs observe/);
  assert.match(job.slice(summary), /if:\s*always\(\)/);
  assert.match(job.slice(summary), /steps\.rdsStart\.outcome/);
  assert.match(job.slice(summary), /steps\.rdsEnd\.outcome/);
  assert.match(job.slice(summary), /nft-rds-resize\.mjs summary/);
});

test('disabled resize preflight records the live class without requiring the baseline or modifying RDS', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
  await preflightDatabase('123-1', {...deps, resizeEnabled: false});
  assert.equal(deps.state.unresizedDatabaseClass, 'db.m8g.2xlarge');
  assert.equal(deps.calls.at(-1)[0], 'persist');
  await preflightDatabase('123-1', {...deps, resizeEnabled: false});
  deps.setInstance({DBInstanceClass: 'db.t4g.small'});
  await assert.rejects(preflightDatabase('123-1', {...deps, resizeEnabled: false}), /class changed/);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

test('disabled resize recovery verifies the recorded class without modifying RDS', async () => {
  const deps = fixture();
  deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
  await preflightDatabase('123-1', {...deps, resizeEnabled: false});
  await rds.verifyDatabaseClassUnchanged('123-1', deps);
  assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
});

for (const [description, change] of [
  ['a changed class', deps => deps.setInstance({DBInstanceClass: 'db.t4g.small'})],
  ['a pending modification', deps => deps.setInstance({PendingModifiedValues: {DBInstanceClass: 'db.t4g.small'}})],
  ['an attempted resize', deps => { deps.state.database = {originalClass: 'db.m8g.2xlarge', upAttempted: true}; }],
  ['a missing recorded class', deps => { delete deps.state.unresizedDatabaseClass; }],
]) {
  test(`disabled resize recovery fails closed for ${description} without modifying RDS`, async () => {
    const deps = fixture();
    deps.setInstance({DBInstanceClass: 'db.m8g.2xlarge'});
    await preflightDatabase('123-1', {...deps, resizeEnabled: false});
    change(deps);
    await assert.rejects(rds.verifyDatabaseClassUnchanged('123-1', deps), /NFT database class/);
    assert.equal(deps.calls.some(call => call[1] === 'modify-db-instance'), false);
  });
}

test('workflow resize steps are enabled by default with an opt-out that verifies the class instead', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  assert.match(workflow, /\n {6}resize-database:\n(?: {8}.*\n)*? {8}type: boolean\n {8}default: true\n/);
  const step = command => {
    const index = workflow.indexOf(`nft-vpc-restore.mjs ${command}`);
    assert.ok(index >= 0, command);
    return workflow.slice(workflow.lastIndexOf('      - name:', index), index);
  };
  assert.match(step('preflight-rds'), /NFT_RESIZE_DATABASE: \$\{\{ inputs\.resize-database == true \}\}/);
  assert.match(step('resize-up'), /if: inputs\.resize-database == true\n/);
  assert.match(step('resize-down'), /if: inputs\.resize-database == true\n/);
  assert.match(step('verify-database-class'), /if: inputs\.resize-database != true\n/);
  const credentials = workflow.slice(workflow.indexOf('name: Refresh credentials before the database resize'), workflow.indexOf('nft-vpc-restore.mjs resize-up'));
  assert.match(credentials, /if: inputs\.resize-database == true\n/);
  const recovery = workflow.slice(workflow.indexOf('  resize-database-after-reset:'), workflow.indexOf('  restore-async-after-database-reset:'));
  assert.ok(recovery.includes('nft-vpc-restore.mjs resize-down') && recovery.includes('nft-vpc-restore.mjs verify-database-class'));
});
