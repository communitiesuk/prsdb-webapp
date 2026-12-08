import assert from 'node:assert/strict';
import {test} from 'node:test';
import {appOrigin, cloneForSimulator, councilOrigin, environment} from '../../../scripts/performance-tests/nft-shared.mjs';

function nftTask() {
  return {
    family: 'prsdb-webapp-nft',
    taskDefinitionArn: 'arn:aws:ecs:eu-west-2:448120078528:task-definition/prsdb-webapp-nft:1',
    containerDefinitions: [{
      name: 'prsdb-webapp',
      environment: [
        {name: 'SPRING_PROFILES_ACTIVE', value: 'default, nft, redis-cluster'},
        {name: 'SPRING_DATA_REDIS_CLUSTER_NODES', value: 'redis.example.test:6379'},
        {name: 'GOV_UK_PAY_MOCK_BASE_URL', value: 'https://old.example.test'},
        {name: 'EPC_REGISTER_CLIENT_ID', value: 'old-id'},
        {name: 'PERFORMANCE_TEST_INTERNAL_ACCESS_PUBLIC_ORIGIN', value: 'https://old.example.test'},
        {name: 'EMAILNOTIFICATIONS_USE_PRODUCTION_NOTIFY', value: 'false'},
        {name: 'EMAILNOTIFICATIONS_ALLOWLIST_FALLBACK_ADDRESS', value: 'fallback@example.test'},
      ],
      secrets: [
        {name: 'EPC_REGISTER_CLIENT_SECRET', valueFrom: 'secret-reference'},
        {name: 'PERFORMANCE_TEST_INTERNAL_ACCESS_PUBLIC_ORIGIN', valueFrom: 'old-origin-reference'},
        {name: 'EMAILNOTIFICATIONS_APIKEY', valueFrom: 'nft-notify-reference'},
      ],
    }],
  };
}

test('per-run app clone enables controlled payment, EPC and council mocks without changing NFT baseline', () => {
  const task = nftTask();
  const original = structuredClone(task);

  const cloned = cloneForSimulator(task);
  const container = cloned.containerDefinitions[0];
  const env = environment(container);

  assert.equal(container.environment.find(value => value.name === 'SPRING_PROFILES_ACTIVE').value,
    'default, nft, redis-cluster,one-login-simulator,performance-test');
  assert.equal(env.SPRING_DATA_REDIS_CLUSTER_NODES, 'redis.example.test:6379');
  assert.equal(env.GOV_UK_PAY_MOCK_BASE_URL, `${appOrigin}/local/gov-uk-pay`);
  assert.equal(env.EPC_REGISTER_CLIENT_ID, 'performance-test');
  assert.equal(env.EPC_REGISTER_CLIENT_SECRET, 'performance-test');
  assert.equal(env.PERFORMANCE_TEST_INTERNAL_ACCESS_PUBLIC_ORIGIN, councilOrigin,
    'Council callback origin was not replaced by the approved NFT origin');
  assert.equal(container.secrets.some(value => value.name === 'EPC_REGISTER_CLIENT_SECRET'), false);
  assert.equal(container.secrets.some(value => value.name === 'PERFORMANCE_TEST_INTERNAL_ACCESS_PUBLIC_ORIGIN'), false);
  assert.deepEqual(container.secrets.find(value => value.name === 'EMAILNOTIFICATIONS_APIKEY'),
    original.containerDefinitions[0].secrets.find(value => value.name === 'EMAILNOTIFICATIONS_APIKEY'));
  assert.equal(env.EMAILNOTIFICATIONS_APIKEY, undefined);
  assert.equal(env.EMAILNOTIFICATIONS_USE_PRODUCTION_NOTIFY, 'false');
  assert.equal(env.EMAILNOTIFICATIONS_ALLOWLIST_FALLBACK_ADDRESS, 'fallback@example.test');
  assert.deepEqual(task, original);
});

test('per-run clone rejects an unexpected baseline profile', async t => {
  for (const value of ['default,nft', 'default,nft,performance-test', 'default,nft,redis-cluster,performance-test',
    'nft,redis-cluster', 'default,nft,redis']) {
    await t.test(value, () => {
      const task = nftTask();
      task.containerDefinitions[0].environment[0].value = value;
      assert.throws(() => cloneForSimulator(task), /Unexpected app baseline profile/);
    });
  }
});
