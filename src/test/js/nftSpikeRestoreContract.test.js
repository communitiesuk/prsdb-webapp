import assert from 'node:assert/strict';
import {test} from 'node:test';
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
  validity: {not_before: '2026-12-10T00:00:00Z', expires_at: '2026-12-11T00:00:00Z'},
};

test('long spike requires a full bounded job window including warmup and drain', () => {
  assert.doesNotThrow(() => validateLongSpikeContract(contract, Date.parse('2026-12-10T20:49:59Z')));
  for (const instant of ['2026-12-09T23:59:59Z', '2026-12-10T20:50:00Z', '2026-12-11T00:00:00Z']) {
    assert.throws(() => validateLongSpikeContract(contract, Date.parse(instant)), /validity/i);
  }
});

test('the protected reviewed contract may approve a later exact spike task revision', () => {
  assert.doesNotThrow(() => validateLongSpikeContract(
    {...contract, task_definition_arn: contract.task_definition_arn.replace(':2', ':3')},
    Date.parse('2026-12-10T08:00:00Z'),
  ));
});

test('long spike rejects missing, stale or altered release contract fields', () => {
  for (const changed of [
    null,
    {...contract, task_definition_arn: contract.task_definition_arn.replace(':2', ':1')},
    {...contract, task_definition_arn: contract.task_definition_arn.replace('spike-15m', 'performance')},
    {...contract, task_definition_arn: contract.task_definition_arn.replace('448120078528', '123456789012')},
    {...contract, task_definition_arn: contract.task_definition_arn.replace('eu-west-2', 'eu-west-1')},
    {...contract, dump: {...contract.dump, sha256: 'a'.repeat(64)}},
    {...contract, certificate: {...contract.certificate, dump_version: 'other'}},
    {...contract, validity: {...contract.validity, expires_at: '2026-12-12T00:00:00Z'}},
    {...contract, validity: {...contract.validity, not_before: 'invalid'}},
  ]) {
    assert.throws(() => validateLongSpikeContract(changed, Date.parse('2026-12-10T08:00:00Z')), /contract/i);
  }
});
