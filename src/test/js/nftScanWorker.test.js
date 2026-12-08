import assert from 'node:assert/strict';
import {test} from 'node:test';
import {environment, validateNotificationStubConfiguration} from '../../../scripts/performance-tests/nft-shared.mjs';
import {cloneForScanWorker} from '../../../scripts/performance-tests/nft-scan-worker.mjs';

function workerTasks() {
  const app = {
    family: 'prsdb-webapp-nft', status: 'ACTIVE',
    containerDefinitions: [{
      name: 'prsdb-webapp',
      image: `448120078528.dkr.ecr.eu-west-2.amazonaws.com/prsdb-webapp:candidate-${'a'.repeat(40)}`,
      environment: [
        {name: 'SPRING_PROFILES_ACTIVE', value: 'default,nft'},
        {name: 'RDS_URL', value: 'jdbc:postgresql://nft-db/database'},
        {name: 'RDS_USERNAME', value: 'nft-user'},
        {name: 'AWS_QUARANTINE_BUCKET', value: 'prsdb-quarantine-nft'},
        {name: 'S3_SAFE_BUCKET_KEY', value: 'prsdb-uploaded-files-nft'},
        {name: 'EMAIL_QUEUE_NAME', value: 'nft-prsdb-email-queue'},
        {name: 'EMAILNOTIFICATIONS_USE_PRODUCTION_NOTIFY', value: 'false'},
        {name: 'EMAILNOTIFICATIONS_ALLOWLIST_FALLBACK_ADDRESS', value: 'fallback@example.test'},
      ],
      secrets: [{name: 'RDS_PASSWORD', valueFrom: 'nft-password'}],
    }],
  };
  const worker = structuredClone(app);
  Object.assign(worker, {
    family: 'prsdb-async-worker-nft', taskDefinitionArn: 'baseline-worker', revision: 4,
    taskRoleArn: 'arn:aws:iam::448120078528:role/nft-async-worker-ecs-task',
    executionRoleArn: 'arn:aws:iam::448120078528:role/nft-ecs-task-execution',
  });
  worker.containerDefinitions[0].name = 'prsdb-async-worker';
  worker.containerDefinitions[0].environment[0].value = 'web-server-deactivated,email-worker,nft';
  worker.containerDefinitions[0].image = 'older-worker-image';
  return {app, worker};
}

test('scan-only worker clone retains pre-simulator profiles and inherits the Notify TEST-key reference unchanged', () => {
  const {app, worker} = workerTasks();
  worker.containerDefinitions[0].secrets.push({name: 'EMAILNOTIFICATIONS_APIKEY', valueFrom: 'nft-notify-reference'});
  const original = structuredClone(worker);
  const copy = cloneForScanWorker(worker, app, {runId: '123-1', expectedSha: 'a'.repeat(40)});
  assert.equal(copy.family, 'prsdb-async-worker-nft-performance-123-1');
  assert.equal(copy.containerDefinitions[0].image, app.containerDefinitions[0].image);
  assert.equal(environment(copy.containerDefinitions[0]).SPRING_PROFILES_ACTIVE,
    'web-server-deactivated,scan-result-worker,nft');
  assert.equal(environment(copy.containerDefinitions[0]).SCAN_RESULT_QUEUE_NAME, 'nft-prsdb-scan-result-queue');
  assert.equal(environment(copy.containerDefinitions[0]).EMAIL_QUEUE_NAME, 'nft-prsdb-email-queue');
  assert.equal(environment(copy.containerDefinitions[0]).SPRING_AUTOCONFIGURE_EXCLUDE, undefined);
  assert.equal(environment(copy.containerDefinitions[0]).EMAILNOTIFICATIONS_USE_PRODUCTION_NOTIFY, 'false');
  assert.equal(environment(copy.containerDefinitions[0]).EMAILNOTIFICATIONS_ALLOWLIST_FALLBACK_ADDRESS, 'fallback@example.test');
  assert.equal(environment(copy.containerDefinitions[0]).EMAILNOTIFICATIONS_APIKEY, undefined);
  assert.deepEqual(copy.containerDefinitions[0].secrets, original.containerDefinitions[0].secrets);
  assert.equal(copy.taskRoleArn, original.taskRoleArn);
  assert.equal(copy.taskDefinitionArn, undefined);
  assert.deepEqual(worker, original);
});

test('scan-only worker clone fails closed for ambiguous profiles, images, roles and database destinations', () => {
  for (const change of [
    ({worker}) => { worker.containerDefinitions[0].environment[0].value = 'local,email-worker'; },
    ({worker}) => { worker.taskRoleArn = 'unapproved-role'; },
    ({app}) => { app.containerDefinitions[0].image = 'unapproved-image'; },
    ({worker}) => { worker.containerDefinitions[0].command = ['override']; },
    ({worker}) => { worker.containerDefinitions[0].environment.find(value => value.name === 'RDS_URL').value = 'different-db'; },
    ({worker}) => { worker.containerDefinitions[0].environment.push({name: 'SCAN_RESULT_QUEUE_NAME', value: 'production-queue'}); },
    ({worker}) => { worker.containerDefinitions[0].environment.find(value => value.name === 'EMAIL_QUEUE_NAME').value = 'production-queue'; },
    ({worker}) => { worker.containerDefinitions[0].environment.push({name: 'EMAIL_QUEUE_LISTENER_AUTO_STARTUP', value: 'false'}); },
  ]) {
    const tasks = workerTasks();
    change(tasks);
    assert.throws(() => cloneForScanWorker(tasks.worker, tasks.app,
      {runId: '123-1', expectedSha: 'a'.repeat(40)}));
  }
});

test('worker rejects even the approved app JVM option in environment or secrets', async t => {
  for (const source of ['environment', 'secrets']) {
    await t.test(source, () => {
      const {worker, app} = workerTasks();
      const container = worker.containerDefinitions[0];
      container[source].push(source === 'environment' ?
        {name: 'JAVA_TOOL_OPTIONS', value: '-Dio.netty.allocator.type=pooled'} :
        {name: 'JAVA_TOOL_OPTIONS', valueFrom: 'synthetic-jvm-reference'});
      assert.throws(() => validateNotificationStubConfiguration(container),
        /Unexpected notification profile or configuration override/);
      assert.throws(() => cloneForScanWorker(worker, app, {runId: '123-1', expectedSha: 'a'.repeat(40)}),
        /Unexpected candidate worker configuration override/);
    });
  }
});
