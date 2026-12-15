import {writeFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {account, awsCommand, formatSafeError, waitFactory} from './nft-shared.mjs';
import {SafeRecoveryError} from './nft-recovery-state.mjs';

function requireCondition(condition, message) {
  if (!condition) throw new SafeRecoveryError(message);
}

function resizeStatusIsEligible(status) {
  return status === 'available' || status === 'storage-optimization';
}

const database = 'nft-database';
const baseline = 'db.t4g.small';
const performance = 'db.m8g.2xlarge';
const minimumStorageGb = 100;
const maximumStorageGb = 500;
// Multi-AZ class changes modify the standby, fail over, then modify the old primary. NFT's conversion to Multi-AZ,
// which builds a whole standby, took 12 minutes, so two instance replacements plus failover are expected within
// about 30 minutes. Each resize step runs under a freshly assumed one-hour orchestrator session, so the wait must
// finish well inside that session.
const resizeTimeoutMs = 50 * 60 * 1000;

export function withResizeTimeout(deps) {
  return {...deps, timeoutMs: resizeTimeoutMs};
}

async function describe(aws) {
  const result = await aws('rds', 'describe-db-instances', {DBInstanceIdentifier: database});
  requireCondition(result.DBInstances?.length === 1 &&
    result.DBInstances[0].DBInstanceIdentifier === database, 'Unexpected NFT database identity');
  return result.DBInstances[0];
}

export async function observeStorageOptimization({aws = awsCommand} = {}) {
  let instance;
  try {
    instance = await describe(aws);
  } catch (error) {
    return {status: 'unknown', error: formatSafeError(error)};
  }
  if (instance.DBInstanceStatus === 'storage-optimization' || instance.StorageOperationStatus === 'Optimizing') {
    return {status: 'observed'};
  }
  if (instance.DBInstanceStatus === 'available' && instance.StorageOperationStatus == null) {
    return {status: 'not-observed'};
  }
  return {status: 'unknown'};
}

export function storageOptimizationSummary(start, end) {
  function label({outcome, status}) {
    if (outcome !== 'success') return 'unknown';
    if (status === 'observed') return 'observed';
    if (status === 'not-observed') return 'not observed at boundary';
    return 'unknown';
  }
  return [
    '### NFT RDS storage optimisation',
    `- Start: ${label(start)}`,
    `- End: ${label(end)}`,
    '',
    'Boundary snapshots may miss optimisation that starts and ends between the snapshots.',
    '',
  ].join('\n');
}

function pendingMatches(instance, target) {
  const pending = instance.PendingModifiedValues ?? {};
  return Object.keys(pending).every(name => name === 'DBInstanceClass' && pending[name] === target);
}

function validateStorage(instance) {
  requireCondition(instance.StorageType === 'gp3' &&
    instance.AllocatedStorage >= minimumStorageGb &&
    instance.AllocatedStorage <= maximumStorageGb &&
    instance.MaxAllocatedStorage === maximumStorageGb,
  'NFT database storage settings do not match the expected gp3 allocation and autoscaling limit');
}

export async function preflightDatabase(runId, overrides = {}) {
  const {aws, state, persist, resizeEnabled} = {
    aws: awsCommand, state: {}, persist: async () => {}, resizeEnabled: true,
    ...overrides,
  };
  requireCondition(/^[1-9]\d*-[1-9]\d*$/.test(runId ?? ''), 'Invalid NFT performance run identity');
  requireCondition(state?.runId === runId, 'NFT database preflight does not match the active restore workflow');
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const instance = await describe(aws);
  requireCondition(resizeStatusIsEligible(instance.DBInstanceStatus) &&
    Object.keys(instance.PendingModifiedValues ?? {}).length === 0,
  'NFT database has pending modifications or is unavailable');
  validateStorage(instance);
  if (resizeEnabled) {
    requireCondition([baseline, performance].includes(instance.DBInstanceClass), 'Unexpected NFT database baseline');
    requireCondition(state.resizePreflightClass === undefined ||
      state.resizePreflightClass === instance.DBInstanceClass, 'NFT database baseline changed during preflight');
    state.resizePreflightClass = instance.DBInstanceClass;
    await persist();
  }
  else {
    requireCondition(typeof instance.DBInstanceClass === 'string' && instance.DBInstanceClass.startsWith('db.'),
      'Unexpected NFT database class');
    requireCondition(state.unresizedDatabaseClass === undefined ||
      state.unresizedDatabaseClass === instance.DBInstanceClass, 'NFT database class changed during the run');
    state.unresizedDatabaseClass = instance.DBInstanceClass;
    await persist();
  }
}

export async function verifyDatabaseClassUnchanged(runId, overrides = {}) {
  const {aws, state} = {aws: awsCommand, state: {}, ...overrides};
  requireCondition(/^[1-9]\d*-[1-9]\d*$/.test(runId ?? ''), 'Invalid NFT performance run identity');
  requireCondition(state?.runId === runId && typeof state.unresizedDatabaseClass === 'string' &&
    state.database === undefined, 'NFT database class recovery state is missing or a resize was attempted');
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const instance = await describe(aws);
  requireCondition(instance.DBInstanceClass === state.unresizedDatabaseClass &&
    resizeStatusIsEligible(instance.DBInstanceStatus) &&
    Object.keys(instance.PendingModifiedValues ?? {}).length === 0,
  'NFT database class changed or has pending modifications; operator recovery required');
}

export async function resizeDatabase(runId, direction, overrides = {}) {
  const deps = {
    aws: awsCommand, sleep: ms => new Promise(resolve => setTimeout(resolve, ms)), now: Date.now,
    timeoutMs: resizeTimeoutMs, pollMs: 15000, ...overrides,
  };
  const {aws, state, persist, checkpoint} = deps;
  requireCondition(/^[1-9]\d*-[1-9]\d*$/.test(runId ?? ''), 'Invalid NFT performance run identity');
  requireCondition(['up', 'down'].includes(direction), 'Invalid NFT database resize direction');
  requireCondition(state?.runId === runId && state.writersStopped === true,
    'Stopped NFT writers and matching recovery state are required');
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  let instance = await describe(aws);
  if (direction === 'up') validateStorage(instance);
  const target = direction === 'up' ? performance : state.database?.originalClass;
  requireCondition([baseline, performance].includes(state.resizePreflightClass) &&
    (direction === 'up' || target === state.resizePreflightClass),
  'NFT database baseline recovery state is missing');
  const progress = state.database ?? {};
  const attempted = direction === 'up' ? 'upAttempted' : 'downAttempted';
  const complete = direction === 'up' ? 'upComplete' : 'downComplete';

  if (state.resizePreflightClass === performance) {
    requireCondition(resizeStatusIsEligible(instance.DBInstanceStatus) &&
      Object.keys(instance.PendingModifiedValues ?? {}).length === 0 &&
      instance.DBInstanceClass === performance, 'NFT database has changed, has pending modifications or is unavailable');
    requireCondition(direction === 'up'
      ? progress.originalClass === performance || (!progress.upAttempted && progress.originalClass === undefined)
      : progress.originalClass === performance && progress.upComplete === true,
    'Unexpected NFT database baseline recovery state');
    progress.originalClass = performance;
    progress[attempted] = true;
    state.database = progress;
    await persist();
    await checkpoint();
    deps.signal?.throwIfAborted();
    progress[complete] = true;
    await persist();
    await checkpoint();
    return;
  }

  if (!progress[attempted]) {
    requireCondition(resizeStatusIsEligible(instance.DBInstanceStatus) &&
      Object.keys(instance.PendingModifiedValues ?? {}).length === 0, 'NFT database has pending modifications or is unavailable');
    requireCondition(instance.DBInstanceClass === (direction === 'up' ? baseline : performance),
      direction === 'up' ? 'Unexpected NFT database baseline' : 'Unexpected NFT database class during recovery');
    if (direction === 'up') progress.originalClass = instance.DBInstanceClass;
    progress[attempted] = true;
    state.database = progress;
    await persist();
    await checkpoint();
    deps.signal?.throwIfAborted();
    await aws('rds', 'modify-db-instance', {
      DBInstanceIdentifier: database, DBInstanceClass: target, ApplyImmediately: true,
    });
  } else {
    requireCondition(progress.originalClass === baseline, 'Unexpected NFT database baseline recovery state');
    requireCondition(instance.DBInstanceClass === target ||
      instance.PendingModifiedValues?.DBInstanceClass === target,
    'Unexpected NFT database state after resize request; operator recovery required');
  }

  await waitFactory(deps)('NFT database resize', async () => {
    instance = await describe(aws);
    requireCondition(pendingMatches(instance, target), 'NFT database has conflicting pending modifications');
    requireCondition([baseline, performance].includes(instance.DBInstanceClass),
      'Unexpected NFT database class during resize');
    return resizeStatusIsEligible(instance.DBInstanceStatus) && instance.DBInstanceClass === target &&
      Object.keys(instance.PendingModifiedValues ?? {}).length === 0;
  }, false, deps.signal);
  progress[complete] = true;
  await persist();
  await checkpoint();
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  try {
    if (process.argv[2] === 'observe') {
      requireCondition(process.env.GITHUB_OUTPUT, 'GITHUB_OUTPUT is required to publish RDS observation');
      const observation = await observeStorageOptimization();
      if (observation.status === 'unknown') {
        console.warn(`::warning::NFT RDS storage optimisation status is unknown${observation.error ? `: ${observation.error}` : ''}`);
      }
      await writeFile(process.env.GITHUB_OUTPUT, `status=${observation.status}\n`, {flag: 'a'});
    } else if (process.argv[2] === 'summary') {
      requireCondition(process.env.GITHUB_STEP_SUMMARY, 'GITHUB_STEP_SUMMARY is required to publish RDS observations');
      const summary = storageOptimizationSummary(
        {outcome: process.env.RDS_START_OUTCOME, status: process.env.RDS_START_STATUS},
        {outcome: process.env.RDS_END_OUTCOME, status: process.env.RDS_END_STATUS},
      );
      await writeFile(process.env.GITHUB_STEP_SUMMARY, summary, {flag: 'a'});
    } else {
      throw new SafeRecoveryError('Unknown NFT database observation operation');
    }
  } catch (error) {
    console.error(`NFT RDS observation failed: ${formatSafeError(error)}`);
    process.exitCode = 1;
  }
}
