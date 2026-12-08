import assert from 'node:assert/strict';
import {test} from 'node:test';
import {cleanupOwnedDatabaseSessions} from '../../../scripts/performance-tests/nft-load-dump.mjs';

const env = {
  FLYWAY_URL: 'jdbc:postgresql://localhost:5432/prsdb',
  FLYWAY_USER: 'test-user',
  FLYWAY_PASSWORD: 'test-password', // pragma: allowlist secret
  GITHUB_RUN_ID: '12345',
  GITHUB_RUN_ATTEMPT: '2',
  NFT_DB_RUN_OWNED: 'true',
};

function dependencies(outputs) {
  const calls = [];
  return {
    calls, env, aws: async () => ({Account: '448120078528'}), log: () => {},
    executeCommand: async (...args) => {
      calls.push(args);
      return {stdout: outputs.shift()};
    },
  };
}

test('owned backend cleanup terminates only this run and refuses remaining database sessions', async () => {
  const deps = dependencies(['2', '0', '0']);
  await cleanupOwnedDatabaseSessions(deps);
  assert.equal(deps.calls.length, 3);
  const cancel = deps.calls[1][1].at(-1);
  assert.match(cancel, /pg_terminate_backend/);
  assert.match(cancel, /application_name = 'nft-run-12345-2'/);
  assert.match(cancel, /usename = current_user/);
  assert.match(cancel, /datname = current_database\(\)/);
  assert.match(cancel, /backend_type = 'client backend'/);
  assert.match(deps.calls[2][1].at(-1), /pid <> pg_backend_pid\(\)/);
  assert.match(deps.calls[2][1].at(-1), /backend_type IS NULL/,
    'sessions whose backend type is hidden from the database user must also block reset');
  assert.notEqual(deps.calls[0][2].env.PGAPPNAME, 'nft-run-12345-2');
});

for (const [description, outputs] of [
  ['termination failures', ['1', '1']],
  ['unrelated or surviving sessions', ['1', '0', '1']],
  ['too many owned sessions', ['101']],
  ['malformed session count', ['not-a-count']],
]) {
  test(`owned backend cleanup fails closed on ${description}`, async () => {
    await assert.rejects(cleanupOwnedDatabaseSessions(dependencies(outputs)));
  });
}

test('owned backend cleanup rejects a forged run identity before querying', async () => {
  const deps = dependencies(['0']);
  deps.env = {...env, GITHUB_RUN_ID: "123' OR true--"};
  await assert.rejects(cleanupOwnedDatabaseSessions(deps), /run identity/);
  assert.equal(deps.calls.length, 0);
});
