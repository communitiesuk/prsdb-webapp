import {account, awsCommand, waitFactory} from './nft-shared.mjs';
import {SafeRecoveryError} from './nft-recovery-state.mjs';

function requireCondition(condition, message) {
  if (!condition) throw new SafeRecoveryError(message);
}

const database = 'nft-database';
const baseline = 'db.t4g.small';
const performance = 'db.m8g.2xlarge';
const minimumStorageGb = 100;
const maximumStorageGb = 500;

async function describe(aws) {
  const result = await aws('rds', 'describe-db-instances', {DBInstanceIdentifier: database});
  requireCondition(result.DBInstances?.length === 1 &&
    result.DBInstances[0].DBInstanceIdentifier === database, 'Unexpected NFT database identity');
  return result.DBInstances[0];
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
  const {aws, state} = {
    aws: awsCommand, state: {},
    ...overrides,
  };
  requireCondition(/^[1-9]\d*-[1-9]\d*$/.test(runId ?? ''), 'Invalid NFT performance run identity');
  requireCondition(state?.runId === runId, 'NFT database preflight does not match the active restore workflow');
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const instance = await describe(aws);
  requireCondition(instance.DBInstanceStatus === 'available' &&
    Object.keys(instance.PendingModifiedValues ?? {}).length === 0,
  'NFT database has pending modifications or is unavailable');
  requireCondition(instance.DBInstanceClass === baseline, 'Unexpected NFT database baseline');
  validateStorage(instance);
}

export async function resizeDatabase(runId, direction, overrides = {}) {
  const deps = {
    aws: awsCommand, sleep: ms => new Promise(resolve => setTimeout(resolve, ms)), now: Date.now,
    timeoutMs: 2400000, pollMs: 15000, ...overrides,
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
  requireCondition(direction === 'up' || target === baseline, 'NFT database baseline recovery state is missing');
  const progress = state.database ?? {};
  const attempted = direction === 'up' ? 'upAttempted' : 'downAttempted';
  const complete = direction === 'up' ? 'upComplete' : 'downComplete';

  if (!progress[attempted]) {
    requireCondition(instance.DBInstanceStatus === 'available' &&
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
    return instance.DBInstanceStatus === 'available' && instance.DBInstanceClass === target &&
      Object.keys(instance.PendingModifiedValues ?? {}).length === 0;
  }, false, deps.signal);
  progress[complete] = true;
  await persist();
  await checkpoint();
}
