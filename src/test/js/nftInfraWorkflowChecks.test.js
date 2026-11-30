import assert from 'node:assert/strict';
import {chmod, mkdtemp, readFile, rm, writeFile} from 'node:fs/promises';
import {spawnSync} from 'node:child_process';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';
import {test} from 'node:test';

const script = fileURLToPath(new URL('../../../scripts/performance-tests/check-nft-infra-workflows.sh', import.meta.url));

async function setup(t, extra = {}) {
  const dir = await mkdtemp(join(tmpdir(), 'nft-infra-workflow-check-'));
  t.after(() => rm(dir, {recursive: true, force: true}));
  const calls = join(dir, 'calls');
  const curl = join(dir, 'curl');
  await writeFile(curl, `#!/bin/sh
echo "$*" >> "$CALLS"
if [ "\${FAIL_API:-0}" = 1 ]; then exit 22; fi
if [ "\${BAD_RESPONSE:-0}" = 1 ]; then echo '::error::UNTRUSTED_OUTPUT'; exit 0; fi
if [ "\${MULTIPLE_RESPONSE:-0}" = 1 ]; then echo '{"total_count":1,"workflow_runs":[{}]}{"total_count":0,"workflow_runs":[]}'; exit 0; fi
case "$*" in
  *"\${ACTIVE_WORKFLOW:-no-match}"*"status=in_progress"*) echo '{"total_count":150,"workflow_runs":[{}]}'; exit 0 ;;
esac
echo '{"total_count":0,"workflow_runs":[]}'
`);
  await chmod(curl, 0o755);
  const result = spawnSync('bash', [script], {
    encoding: 'utf8',
    env: {...process.env, PATH: `${dir}:${process.env.PATH}`, CALLS: calls, ...extra},
  });
  return {result, calls: await readFile(calls, 'utf8').catch(error => {
    if (error.code === 'ENOENT') return '';
    throw error;
  })};
}

test('checks NFT infra apply and deploy using the public API', async t => {
  const {result, calls} = await setup(t);
  assert.equal(result.status, 0);
  for (const workflow of ['apply-nft.yml', 'deploy-nft.yml']) assert.match(calls, new RegExp(workflow));
  for (const status of ['queued', 'in_progress', 'waiting', 'requested', 'pending']) {
    assert.ok(calls.includes(`status=${status}`));
  }
  assert.doesNotMatch(calls, /authorization|token/i);
});

for (const extra of [
  {ACTIVE_WORKFLOW: 'apply-nft.yml'},
  {ACTIVE_WORKFLOW: 'deploy-nft.yml'},
  {FAIL_API: '1'},
  {BAD_RESPONSE: '1'},
  {MULTIPLE_RESPONSE: '1'},
]) {
  test(`fails closed when the infra check detects ${JSON.stringify(extra)}`, async t => {
    const {result} = await setup(t, extra);
    assert.notEqual(result.status, 0);
    assert.doesNotMatch(result.stderr, /UNTRUSTED_OUTPUT/);
  });
}

test('performance workflow checks infra before any NFT mutation', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const check = workflow.indexOf('check-nft-infra-workflows.sh');
  const pause = workflow.indexOf('nft-vpc-restore.mjs pause-maintenance');
  assert.ok(check >= 0 && check < pause);
  assert.doesNotMatch(workflow, /nft-rds-resize\.mjs (acquire|release)/);
});
