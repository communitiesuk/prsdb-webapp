import assert from 'node:assert/strict';
import {spawnSync} from 'node:child_process';
import {mkdtemp, rm, writeFile} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {test} from 'node:test';
import {fileURLToPath} from 'node:url';
import {validateLongSpikeContract} from '../../../scripts/performance-tests/nft-vpc-restore.mjs';

const digest = '68c3b3e557183b82f2b1cb62fb138f1237eb385ee2b183036ec627c8a6d859af';
const version = 'zv2WNRUtLyGKfdMKVPj97DbkEOV91zfo';
const contract = {
  task_definition_arn: 'arn:aws:ecs:eu-west-2:448120078528:task-definition/prsdb-nft-vpc-restore-spike-15m:2',
  dump: {
    bucket: 'prsdb-seed-data-nft', key: `spike-seeds/pdjb-554/${digest}/seed-data.dump`,
    version, bytes: '1640429632', sha256: digest,
  },
  certificate: {
    key: 'seeding/certificate_template.png', version: 'Slbxit8aPt6zL27XiKXCsUQGWx.vRNnO',
    dump_version: version, dump_bytes: '1640429632', dump_sha256: digest,
  },
};

test('approved immutable contract does not depend on the date', t => {
  for (const instant of ['2026-12-09T23:59:59Z', '2026-12-11T00:00:00Z', '2027-01-01T00:00:00Z']) {
    t.mock.method(Date, 'now', () => Date.parse(instant));
    assert.doesNotThrow(() => validateLongSpikeContract(contract));
    t.mock.restoreAll();
  }
});

test('the protected reviewed contract may approve a later exact spike task revision', () => {
  assert.doesNotThrow(() => validateLongSpikeContract(
    {...contract, task_definition_arn: contract.task_definition_arn.replace(':2', ':3')},
  ));
});

test('long spike rejects missing, stale or altered release contract fields', () => {
  for (const changed of [
    null,
    {...contract, task_definition_arn: contract.task_definition_arn.replace(':2', ':1')},
    {...contract, task_definition_arn: contract.task_definition_arn.replace('spike-15m', 'performance')},
    {...contract, task_definition_arn: contract.task_definition_arn.replace('448120078528', '123456789012')},
    {...contract, task_definition_arn: contract.task_definition_arn.replace('eu-west-2', 'eu-west-1')},
    {...contract, dump: undefined},
    {...contract, certificate: undefined},
    {...contract, dump: {...contract.dump, sha256: 'a'.repeat(64)}},
    {...contract, dump: {...contract.dump, extra: 'unexpected'}},
    {...contract, certificate: {...contract.certificate, dump_version: 'other'}},
    {...contract, validity: {not_before: '2026-12-10T00:00:00Z', expires_at: '2026-12-11T00:00:00Z'}},
  ]) {
    assert.throws(() => validateLongSpikeContract(changed), /contract/i);
  }
});

test('pre-load contract check requires the same run and exact approved checkpoint identity', async () => {
  const directory = await mkdtemp(join(tmpdir(), 'nft-spike-contract-'));
  const path = join(directory, 'state.json');
  const script = fileURLToPath(new URL('../../../scripts/performance-tests/nft-vpc-restore.mjs', import.meta.url));
  const state = {runId: '123-1', taskDefinition: contract.task_definition_arn, spikeRestoreContract: contract};
  const run = async (checkpoint, selectedContract = contract) => {
    await writeFile(path, JSON.stringify(checkpoint));
    return spawnSync(process.execPath, [script, 'check-spike-contract'], {
      encoding: 'utf8',
      env: {...process.env, NFT_RESTORE_STATE_PATH: path, NFT_SPIKE_PROFILE: 'long',
        NFT_RESTORE_TASK_DEFINITION: contract.task_definition_arn, NFT_SPIKE_RESTORE_CONTRACT: JSON.stringify(selectedContract),
        GITHUB_RUN_ID: '123', GITHUB_RUN_ATTEMPT: '1'},
    });
  };
  try {
    assert.equal((await run(state)).status, 0);
    const altered = {...contract, dump: {...contract.dump, sha256: 'a'.repeat(64)}};
    for (const [checkpoint, selected] of [
      [{...state, runId: '124-1'}, contract],
      [{...state, taskDefinition: contract.task_definition_arn.replace(':2', ':3')}, contract],
      [{...state, spikeRestoreContract: altered}, contract],
      [{...state, spikeRestoreContract: altered}, altered],
    ]) {
      assert.notEqual((await run(checkpoint, selected)).status, 0);
    }
  } finally {
    await rm(directory, {recursive: true, force: true});
  }
});
