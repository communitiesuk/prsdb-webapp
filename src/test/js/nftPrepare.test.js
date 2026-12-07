import assert from 'node:assert/strict';
import {test} from 'node:test';
import {prepareEnvironment} from '../../../scripts/performance-tests/nft-prepare.mjs';
import {account, taskPrefix} from '../../../scripts/performance-tests/nft-shared.mjs';

const appArn = `${taskPrefix}prsdb-webapp-nft:142`;
const simulatorArn = `${taskPrefix}prsdb-one-login-simulator-nft:7`;
const service = (serviceName, taskDefinition, desiredCount, runningCount = desiredCount) => ({
  serviceName, status: 'ACTIVE', taskDefinition, desiredCount, runningCount, pendingCount: 0,
  deployments: [{taskDefinition, rolloutState: 'COMPLETED'}],
});

async function prepareWithAppBaseline(app) {
  const calls = [];
  const aws = async (serviceName, operation, input) => {
    calls.push(operation);
    if (operation === 'get-caller-identity') return {Account: account};
    if (operation === 'describe-services') return {services: [app, service('nft-one-login-simulator', simulatorArn, 0)]};
    throw new Error(`stop after baseline: ${operation}`);
  };
  const error = await prepareEnvironment({runnerIp: '203.0.113.10', runId: '123-1', expectedSha: 'a'.repeat(40)}, {aws, log: () => {}})
    .then(() => assert.fail('expected preparation to stop'), caught => caught);
  return {error, calls};
}

test('preparation records an autoscaled app baseline at its stable running count', async () => {
  const {error, calls} = await prepareWithAppBaseline(service('nft-app', appArn, 2));
  assert.match(error.message, /stop after baseline: describe-task-definition/);
  assert.deepEqual(error.state.originalApp, {taskDefinition: appArn, desiredCount: 2});
  assert.equal(calls.includes('update-service'), false);
});

test('preparation rejects a stopped or still-scaling app baseline before any change', async t => {
  for (const [name, app] of [['stopped', service('nft-app', appArn, 0)], ['scaling', service('nft-app', appArn, 3, 2)]]) {
    await t.test(name, async () => {
      const {error, calls} = await prepareWithAppBaseline(app);
      assert.match(error.message, /App baseline is not stable/);
      assert.equal(calls.includes('describe-task-definition'), false);
    });
  }
});
