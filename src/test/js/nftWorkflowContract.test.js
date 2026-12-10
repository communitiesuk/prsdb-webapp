import assert from 'node:assert/strict';
import {spawnSync} from 'node:child_process';
import {readFile} from 'node:fs/promises';
import {test} from 'node:test';
import {journeyFixtures, uuidFor} from './nftJourneyFixtures.js';

test('startup fixtures are reverified after the temporary task switch and before any load', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const prepare = workflow.indexOf('      - name: Prepare environment\n');
  const verify = workflow.indexOf('      - name: Verify initialized fixtures before load\n');
  const load = workflow.indexOf('nft-gatling.mjs basicJourneys');
  assert.ok(prepare > 0 && verify > prepare && load > verify);
  const step = workflow.slice(verify).split('\n      - ')[0];
  assert.match(step, /uses: \.\/\.github\/actions\/verify-nft-database/);
  assert.match(step, /mode: initialized/);
  assert.doesNotMatch(step, /continue-on-error/);
});

test('manual performance dispatch checks that the temporary branch PR remains open', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const changes = workflow.split('\n  changes:\n')[1].split('    runs-on:')[0];
  assert.match(workflow, /^on:\n  workflow_dispatch:/m);
  assert.match(changes, /github\.event_name == 'workflow_dispatch'/);
  assert.match(changes, /github\.ref == 'refs\/heads\/nft'/);
  assert.match(changes, /github\.ref == 'refs\/heads\/feat\/PDJB-553-nft-latency-gates-and-harness-fixes'/);
  const changesJob = workflow.split('\n  changes:\n')[1].split('\n  compile-gatling:\n')[0];
  assert.match(changesJob, /pull-requests: read/);
  const guard = workflow.split('      - name: Authorise performance dispatch\n')[1].split('\n      - name:')[0];
  assert.match(guard, /GH_TOKEN: \$\{\{ github\.token }}/);
  assert.doesNotMatch(guard, /continue-on-error/);
  assert.ok(workflow.indexOf('      - name: Authorise performance dispatch\n') < workflow.indexOf('      - name: Compare NFT head with previous success\n'));
  const shell = guard.split('        run: |\n')[1].split('\n').map(line => line.replace(/^          /, '')).join('\n');
  const branch = 'refs/heads/feat/PDJB-553-nft-latency-gates-and-harness-fixes';
  const sha = 'a'.repeat(40);
  const pr = {
    state: 'open', merged: false, merged_at: null,
    head: {ref: branch.slice('refs/heads/'.length), sha, repo: {full_name: 'communitiesuk/prsdb-webapp'}},
    base: {ref: 'main', repo: {full_name: 'communitiesuk/prsdb-webapp'}},
  };
  const run = (overrides = {}, response = pr) => spawnSync('bash', ['-eu', '-c', `
    gh() {
      [[ "$*" == "api repos/communitiesuk/prsdb-webapp/pulls/2575" ]] || return 2
      printf '%s' "$MOCK_RESPONSE"
      [[ "$MOCK_API_FAILURE" != true ]]
    }
    ${shell}
  `], {env: {...process.env, GITHUB_EVENT_NAME: 'workflow_dispatch', GITHUB_REPOSITORY: 'communitiesuk/prsdb-webapp',
    GITHUB_REF: branch, GITHUB_SHA: sha, REQUESTED_SPIKE_PROFILE: 'short',
    MOCK_API_FAILURE: 'false', MOCK_RESPONSE: JSON.stringify(response), ...overrides}, encoding: 'utf8'});
  assert.equal(run().status, 0);
  assert.notEqual(run({}, {...pr, state: 'closed'}).status, 0);
  assert.notEqual(run({}, {...pr, state: 'closed', merged: true, merged_at: '2026-01-01T00:00:00Z'}).status, 0);
  assert.notEqual(run({MOCK_API_FAILURE: 'true'}).status, 0);
  assert.notEqual(run({MOCK_RESPONSE: 'invalid json'}).status, 0);
  assert.notEqual(run({}, {...pr, head: {...pr.head, sha: 'b'.repeat(40)}}).status, 0);
  assert.notEqual(run({}, {...pr, head: {...pr.head, ref: 'another-branch'}}).status, 0);
  assert.notEqual(run({}, {...pr, head: {...pr.head, repo: {full_name: 'someone/fork'}}}).status, 0);
  assert.notEqual(run({}, {...pr, base: {...pr.base, ref: 'nft'}}).status, 0);
  assert.notEqual(run({GITHUB_EVENT_NAME: 'push'}).status, 0);
  assert.notEqual(run({GITHUB_EVENT_NAME: 'push', GITHUB_REF: 'refs/heads/nft'}).status, 0);
  assert.notEqual(run({GITHUB_REF: 'refs/heads/another-branch'}).status, 0);
  assert.notEqual(run({GITHUB_REPOSITORY: 'someone/fork'}).status, 0);
  assert.notEqual(run({REQUESTED_SPIKE_PROFILE: 'long'}).status, 0);
  assert.equal(run({GITHUB_REF: 'refs/heads/nft', MOCK_API_FAILURE: 'true'}).status, 0);
  const marker = workflow.split('\n  marker:\n')[1].split('    runs-on:')[0];
  assert.match(marker, /always\(\) && github\.ref == 'refs\/heads\/nft' &&/);
});

test('combined workflow requires paid and council exports and preserves full-run-only success markers', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const ramp = workflow.split('id: rampedJourneys\n')[1].split('\n      - name:')[0];
  const summary = workflow.split('- name: Summarise journey outcomes\n')[1].split('\n      - name:')[0];
  const action = await readFile(new URL('../../../.github/actions/verify-nft-database/action.yml', import.meta.url), 'utf8');
  for (const [mode, id, variable] of [
    ['paid-registration', 'exportPaidRegistrationFixtures', 'EXPORT_PAID_REGISTRATION'],
    ['council-read', 'exportCouncilReadFixtures', 'EXPORT_COUNCIL_READ'],
  ]) {
    assert.ok(action.includes(`${mode}-fixtures`));
    assert.ok(workflow.includes(`mode: ${mode}-fixtures`));
    assert.ok(workflow.indexOf(`id: ${id}\n`) < workflow.indexOf('id: rampedJourneys\n'));
    assert.ok(ramp.includes(`steps.${id}.outcome == 'success'`));
    assert.ok(summary.includes(`${variable}: \${{ steps.${id}.outcome }}`));
  }
  const environment = Object.fromEntries([...summary.matchAll(/^\s+([A-Z_0-9]+): \$\{\{ steps\.[^.]+\.outcome }}/gm)]
    .map(([, name]) => [name, 'success']));
  environment.GITHUB_STEP_SUMMARY = '/dev/null';
  environment.NFT_SPIKE_FIXTURE_MODE = 'false';
  const shell = summary.split('        run: |\n')[1].split('\n').map(line => line.replace(/^          /, '')).join('\n');
  assert.equal(spawnSync('bash', ['-euo', 'pipefail', '-c', shell], {env: environment, encoding: 'utf8'}).status, 0);
  for (const variable of ['EXPORT_PAID_REGISTRATION', 'EXPORT_COUNCIL_READ', 'RAMPED_JOURNEYS']) {
    for (const outcome of ['failure', 'skipped', '']) {
      assert.notEqual(spawnSync('bash', ['-euo', 'pipefail', '-c', shell], {
        env: {...environment, [variable]: outcome}, encoding: 'utf8',
      }).status, 0, `${variable} ${outcome || 'missing'} must fail`);
    }
  }
  const spike = {...environment, NFT_SPIKE_FIXTURE_MODE: 'true', RAMPED_JOURNEYS: 'skipped', RESTORED_7: 'skipped',
    RESTORED_8: 'skipped', RESTORED_9: 'skipped', RESTORED_11: 'skipped', RESTORED_12: 'skipped',
    RESTORED_13: 'skipped', RESTORED_15: 'skipped'};
  const runSpike = env => spawnSync('bash', ['-eo', 'pipefail', '-c', shell], {env, encoding: 'utf8'});
  assert.equal(runSpike(spike).status, 0);
  for (const variable of ['SPIKE_AND_RECOVERY', 'SPIKE_AGENT_FIXTURES', 'SPIKE_JOINT_FIXTURES', 'RESTORED_16']) {
    for (const outcome of ['failure', 'skipped', '']) {
      assert.notEqual(runSpike({...spike, [variable]: outcome}).status, 0, `spike ${variable} ${outcome || 'missing'} must fail`);
    }
  }
  const markerCondition = workflow.split('\n  marker:\n')[1].split('    runs-on:')[0];
  assert.ok(markerCondition.includes("github.ref == 'refs/heads/nft'"));
  assert.ok(markerCondition.includes("needs.changes.outputs.run == 'true'"));
  assert.ok(!markerCondition.includes("== 'skipped'"));
});

test('workload selection is validated before restore and applied on both compile and load runners', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const job = name => workflow.split(`\n  ${name}:\n`)[1].split(/\n  [a-z][a-z-]+:/)[0];
  assert.ok(job('changes').indexOf('Authorise performance dispatch') < job('changes').indexOf('nft-workload.mjs --check'));
  assert.ok(job('changes').indexOf('nft-workload.mjs --check') < job('changes').indexOf('id: changes'));
  for (const [name, next] of [
    ['compile-gatling', './gradlew gatlingClasses'],
    ['performance-tests', 'actions/download-artifact@'],
  ]) {
    const source = job(name);
    assert.match(source, /EXPECTED_APP_SHA: \$\{\{ needs.changes.outputs.spike == 'true' && needs.changes.outputs.sha \|\| inputs.expected-app-sha }}/);
    assert.ok(source.indexOf('run: node scripts/performance-tests/nft-workload.mjs\n') < source.indexOf(next));
    assert.doesNotMatch(source.split('Select the application-matched workload')[1].split('\n      - ')[0], /continue-on-error/);
  }
  assert.match(job('compile-gatling'), /build\/nft-workload\.json/);
  assert.match(job('restore-dataset'), /needs: changes/);
  const deploy = await readFile(new URL('../../../.github/workflows/build-and-deploy-nft.yml', import.meta.url), 'utf8');
  assert.doesNotMatch(deploy, /feat\/PDJB-553|workflow_dispatch/);
});

test('concurrent preparation precedes ramp and correctness journeys use fresh exports', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const position = name => {
    const found = workflow.indexOf(`id: ${name}\n`);
    assert.notEqual(found, -1, name);
    return found;
  };
  for (const id of ['exportRampTeam', 'exportRampAgentAccess', 'exportRampJointAcceptance', 'exportRampOffboarding']) {
    assert.ok(position(id) < position('rampedJourneys'));
    assert.ok(workflow.includes(`steps.${id}.outcome == 'success'`));
  }
  for (const id of ['exportAgentFixtures', 'exportJointFixtures', 'exportOffboardingFixtures']) {
    assert.ok(position('rampedJourneys') < position(id));
  }
  assert.match(workflow, /gatling\.ramp\.operatorFixtureOffset=11/);
  assert.match(workflow, /gatling\.ramp\.additionalPerMinute=1/);
});

test('workflow token matchers select current prepared invitations and reject mismatches', async () => {
  const {runInNewContext} = await import('node:vm');
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const steps = workflow.split('\n      - name: ').map(step => ({
    id: step.match(/^\s+id: (\w+)$/m)?.[1],
    script: step.match(/node --input-type=module -[^\n]*<<'NODE'\n([\s\S]*?)\n          NODE/)?.[1]
      ?.replace(/^ {10}/gm, '').replace(/^import .*;\n/gm, ''),
  })).filter(step => step.script);
  const spikeIds = ['spikePhases', 'validateSpikeAgentFixtures', 'validateSpikeJointFixtures'];
  const scripts = steps.filter(step => !spikeIds.includes(step.id)).map(step => step.script);
  const spikeScripts = Object.fromEntries(steps.filter(step => spikeIds.includes(step.id)).map(step => [step.id, step.script]));
  assert.equal(scripts.length, 8);
  assert.deepEqual(Object.keys(spikeScripts).sort(), [...spikeIds].sort());
  const team = journeyFixtures('organisation-team-ramp');
  const teamPrepared = team.map(({invitationToken, invitedEmail, ...row}) => row);
  const teamCurrent = team.map(row => ({...row, invitedEmail: `org-team-123-2-${row.organisationId}-kept@example.com`}));
  const agent = journeyFixtures('agent');
  const agentCurrent = agent.map(row => ({...row, token: uuidFor(row.propertyOwnershipId),
    invitedEmail: `agent-access-${row.propertyOwnershipId}@example.test`, hasPassword: false}));
  const joint = journeyFixtures('joint');
  const jointCurrent = joint.map(row => ({...row, token: uuidFor(row.propertyOwnershipId), invitationId: row.propertyOwnershipId}));
  const organisation = journeyFixtures('organisation', 39).map((_, i) => ({
    subject: `admin-${i}`, organisationId: i + 1, registrationNumber: i + 100, name: `Organisation ${i}`,
  }));
  const sequentialTeam = organisation.slice(22).map(row => ({...row, invitationToken: uuidFor(row.organisationId),
    invitedEmail: `org-team-123-2-${row.organisationId}-kept@example.com`}));
  const makeFiles = () => ({
    '/runner/nft-organisation-team-ramp-preparation-fixtures.json': teamPrepared,
    '/runner/nft-organisation-team-ramp-fixtures.json': teamCurrent,
    '/runner/nft-agent-fixtures.json': agent,
    '/runner/nft-agent-access-fixtures.json': agentCurrent,
    '/runner/nft-joint-fixtures.json': joint,
    '/runner/nft-joint-accept-fixtures.json': jointCurrent,
    '/runner/nft-offboarding-fixtures.json': journeyFixtures('offboarding'),
    '/runner/nft-organisation-fixtures.json': organisation,
    '/runner/nft-organisation-team-preparation-fixtures.json': organisation.slice(22),
    '/runner/nft-organisation-team-fixtures.json': sequentialTeam,
  });
  const executeScript = (script, files, ...paths) => {
    const writes = {};
    runInNewContext(script, {
      process: {argv: ['node', '-', ...paths], env: {RUNNER_TEMP: '/runner', GITHUB_RUN_ID: '123', GITHUB_RUN_ATTEMPT: '2'}},
      readFileSync: path => JSON.stringify(files[path]),
      writeFileSync: (path, data, options) => { assert.equal(options.mode, 0o600); writes[path] = JSON.parse(data); },
      join: (...parts) => parts.join('/'),
    });
    return writes;
  };
  const execute = (index, files, ...paths) => executeScript(scripts[index], files, ...paths);
  const files = makeFiles();
  files['/runner/nft-agent-access-fixtures.json'] = [...agentCurrent].reverse();
  const writes = execute(0, files);
  assert.deepEqual(writes['/runner/nft-ramp-agent.json'], agentCurrent);
  assert.deepEqual(writes['/runner/nft-ramp-team.json'], teamCurrent);
  assert.deepEqual(writes['/runner/nft-ramp-joint.json'], jointCurrent);
  assert.deepEqual(execute(2, files, '/runner/nft-organisation-team-preparation-fixtures.json', '/runner/nft-organisation-team-fixtures.json')
    ['/runner/nft-organisation-team-fixtures.json'], sequentialTeam);
  assert.deepEqual(execute(4, files, '/runner/nft-agent-fixtures.json', '/runner/nft-agent-access-fixtures.json')
    ['/runner/nft-agent-access-fixtures.json'], agentCurrent);
  assert.deepEqual(execute(6, files, '/runner/nft-joint-fixtures.json', '/runner/nft-joint-accept-fixtures.json')
    ['/runner/nft-joint-accept-fixtures.json'], jointCurrent);
  const newTeam = teamPrepared.map(row => ({...row, subject: `fresh-${row.subject}`, organisationId: row.organisationId + 1000}));
  const teamPaths = ['/runner/team-preparation.json', '/runner/profiles.json', '/runner/team-ramp.json'];
  const teamInputs = {[teamPaths[0]]: newTeam, [teamPaths[1]]: organisation, [teamPaths[2]]: teamCurrent};
  execute(1, teamInputs, ...teamPaths);
  const overlap = structuredClone(teamInputs);
  overlap[teamPaths[0]][0].subject = teamCurrent[0].subject;
  assert.throws(() => execute(1, overlap, ...teamPaths), /actors overlap/);
  for (const [index, family, count, field] of [
    [3, 'agent', 28, 'ownerSubject'],
    [5, 'joint', 28, 'inviteeSubject'],
    [7, 'offboarding', 17, 'subject'],
  ]) {
    const candidates = journeyFixtures(family, count + 28);
    const ramp = candidates.slice(0, count);
    const paths = [`/runner/nft-${family}-fixtures.json`, `/runner/nft-ramp-${family}.json`];
    const input = {[paths[0]]: candidates, [paths[1]]: ramp};
    const selected = execute(index, input, ...paths)[paths[0]];
    assert.deepEqual(selected, candidates.slice(count));
    assert.ok(selected.every(row => !ramp.some(used => used[field] === row[field])));
    const insufficient = {[paths[0]]: candidates.slice(0, -1), [paths[1]]: ramp};
    assert.throws(() => execute(index, insufficient, ...paths), /Insufficient correctness actors/);
  }
  for (const [index, path, mutate, args] of [
    [0, '/runner/nft-organisation-team-ramp-fixtures.json', rows => { rows[0].invitedEmail = 'old-run@example.com'; }, []],
    [0, '/runner/nft-agent-access-fixtures.json', rows => rows.pop(), []],
    [0, '/runner/nft-joint-accept-fixtures.json', rows => { rows[0].invitedEmail = 'wrong@example.com'; }, []],
    [2, '/runner/nft-organisation-team-fixtures.json', rows => { rows[0].subject = 'wrong'; }, ['/runner/nft-organisation-team-preparation-fixtures.json', '/runner/nft-organisation-team-fixtures.json']],
    [4, '/runner/nft-agent-access-fixtures.json', rows => { rows[0].invitedEmail = 'wrong@example.com'; }, ['/runner/nft-agent-fixtures.json', '/runner/nft-agent-access-fixtures.json']],
    [6, '/runner/nft-joint-accept-fixtures.json', rows => rows.pop(), ['/runner/nft-joint-fixtures.json', '/runner/nft-joint-accept-fixtures.json']],
  ]) {
    const broken = structuredClone(makeFiles());
    mutate(broken[path]);
    assert.throws(() => execute(index, broken, ...args), /invitations? .*match/i);
  }
  const spikeTeamPrepared = journeyFixtures('organisation-team-ramp-preparation', 52);
  const spikeAgent = journeyFixtures('agent', 80);
  const spikeAgentCurrent = spikeAgent.map(row => ({...row, token: uuidFor(row.propertyOwnershipId),
    invitedEmail: `agent-access-${row.propertyOwnershipId}@example.test`, hasPassword: false}));
  const spikeJoint = journeyFixtures('joint', 80);
  const spikeJointCurrent = spikeJoint.map(row => ({...row, token: uuidFor(row.propertyOwnershipId), invitationId: row.propertyOwnershipId}));
  const spikeOffboarding = journeyFixtures('offboarding', 80);
  const spikeFiles = () => structuredClone({
    '/runner/nft-organisation-team-ramp-preparation-fixtures.json': spikeTeamPrepared,
    '/runner/nft-organisation-team-ramp-fixtures.json': spikeTeamPrepared.map(row => ({...row,
      invitationToken: uuidFor(row.organisationId), invitedEmail: `org-team-123-2-${row.organisationId}-kept@example.com`})),
    '/runner/nft-agent-fixtures.json': spikeAgent,
    '/runner/nft-agent-access-fixtures.json': [...spikeAgentCurrent].reverse(),
    '/runner/nft-joint-fixtures.json': spikeJoint,
    '/runner/nft-joint-accept-fixtures.json': spikeJointCurrent,
    '/runner/nft-offboarding-fixtures.json': spikeOffboarding,
  });
  const spikeWrites = executeScript(spikeScripts.spikePhases, spikeFiles());
  assert.equal(spikeWrites['/runner/nft-ramp-team.json'].length, 52);
  assert.deepEqual(spikeWrites['/runner/nft-ramp-agent.json'], spikeAgentCurrent.slice(0, 52));
  assert.deepEqual(spikeWrites['/runner/nft-ramp-agent-correctness.json'], spikeAgentCurrent.slice(52));
  assert.deepEqual(spikeWrites['/runner/nft-ramp-joint.json'], spikeJointCurrent.slice(0, 52));
  assert.deepEqual(spikeWrites['/runner/nft-ramp-joint-correctness.json'], spikeJointCurrent.slice(52));
  assert.deepEqual(spikeWrites['/runner/nft-ramp-offboarding.json'], spikeOffboarding.slice(0, 52));
  for (const [path, mutate, error] of [
    ['/runner/nft-agent-access-fixtures.json', rows => rows.pop(), /do not match/],
    ['/runner/nft-joint-accept-fixtures.json', rows => { rows[0].invitedEmail = 'wrong@example.com'; }, /do not match/],
    ['/runner/nft-offboarding-fixtures.json', rows => rows.pop(), /Insufficient exclusive property deregistration/],
  ]) {
    const broken = spikeFiles();
    mutate(broken[path]);
    assert.throws(() => executeScript(spikeScripts.spikePhases, broken), error);
  }
  for (const [id, family, reserved] of [
    ['validateSpikeAgentFixtures', 'agent', spikeWrites['/runner/nft-ramp-agent-correctness.json']],
    ['validateSpikeJointFixtures', 'joint', spikeWrites['/runner/nft-ramp-joint-correctness.json']],
  ]) {
    const paths = ['/runner/reserved.json', `/runner/nft-${family}-fixtures.json`, '/runner/current.json'];
    const writes = executeScript(spikeScripts[id], {[paths[0]]: reserved}, ...paths);
    assert.deepEqual(writes[paths[1]], reserved);
    assert.deepEqual(writes[paths[2]], reserved);
    for (const invalid of [reserved.slice(1), reserved.map((row, i) => i === 0 ? {...row, token: 'not-a-token'} : row)]) {
      assert.throws(() => executeScript(spikeScripts[id], {[paths[0]]: invalid}, ...paths), /reserved .* fixtures are incomplete/);
    }
  }
});

test('autoscaling resumes only after preparation and before load, with Multi-AZ resize job headroom', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const performance = workflow.split('\n  performance-tests:\n')[1].split('\n  stop-writers-for-reset:\n')[0];
  const resume = performance.indexOf('nft-vpc-restore.mjs resume-scaling');
  assert.equal(workflow.split('nft-vpc-restore.mjs resume-scaling').length, 2);
  assert.ok(performance.indexOf('nft-vpc-restore.mjs start\n') < resume);
  assert.ok(performance.indexOf('run: node scripts/performance-tests/nft-prepare.mjs') < resume);
  assert.ok(resume < performance.indexOf('id: exportOwners\n'));
  assert.ok(resume < performance.indexOf('- name: Run basic Gatling journeys'));
  const resumeStep = performance.slice(performance.lastIndexOf('- name:', resume), resume);
  assert.doesNotMatch(resumeStep, /continue-on-error|if:/);
  const jobTimeout = job => Number(workflow.split(`\n  ${job}:\n`)[1].match(/timeout-minutes: (\d+)/)[1]);
  assert.equal(jobTimeout('restore-dataset'), 120);
  assert.equal(jobTimeout('resize-database-after-reset'), 70);
});

test('post-restore and post-load recovery require verified migrations, quiescent writers and session cleanup', async () => {
  const {runInNewContext} = await import('node:vm');
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  const job = name => workflow.split(`\n  ${name}:\n`)[1].split(/\n  [a-z][a-z-]+:/)[0];
  const enabled = (name, needs) => {
    const expression = job(name).split('    if: >-\n')[1].split(/\n    (?:environment|uses):/)[0].trim();
    const js = expression.replace(/always\(\)/g, 'true').replace(
      /needs\.([\w-]+)\.(result|outputs\.[\w-]+)/g,
      (_, name, field) => JSON.stringify(field === 'result' ? needs[name]?.result : needs[name]?.outputs?.[field.slice(8)]),
    );
    return runInNewContext(js);
  };
  const needs = {
    changes: {result: 'success', outputs: {run: 'true'}},
    'restore-dataset': {result: 'failure', outputs: {'migrations-verified': 'true'}},
    'stop-writers-for-reset': {result: 'success'},
    'cleanup-database-sessions': {result: 'success'},
    'reset-database': {result: 'success'},
    'restore-app-after-database-reset': {result: 'success'},
    'restore-async-after-database-reset': {result: 'success'},
  };
  assert.equal(enabled('reset-database', needs), true);
  assert.equal(enabled('restore-maintenance-schedules', needs), true);
  const postLoadFailure = structuredClone(needs);
  postLoadFailure['restore-dataset'].result = 'success';
  assert.equal(enabled('reset-database', postLoadFailure), true);
  for (const [component, field, value] of [
    ['changes', 'result', 'failure'],
    ['restore-dataset', 'migrations-verified', ''],
    ['stop-writers-for-reset', 'result', 'failure'],
    ['cleanup-database-sessions', 'result', 'failure'],
  ]) {
    const broken = structuredClone(needs);
    if (field === 'result') broken[component].result = value;
    else broken[component].outputs[field] = value;
    assert.equal(enabled('reset-database', broken), false, `${component} ${field}`);
  }
  for (const component of ['cleanup-database-sessions', 'reset-database',
    'restore-app-after-database-reset', 'restore-async-after-database-reset']) {
    const broken = structuredClone(needs);
    broken[component].result = 'failure';
    assert.equal(enabled('restore-maintenance-schedules', broken), false, component);
  }
  const reset = job('reset-database');
  assert.match(reset, /checkout-ref: \$\{\{ github\.sha }}/);
  assert.match(reset, /skip-ecs-update: true/);
  const app = job('restore-app-after-database-reset');
  assert.ok(app.indexOf('start-after-reset') < app.indexOf('id: verify_recovered_qa'));
  assert.match(app, /steps\.verify_recovered_qa\.outcome != 'success'.*restore_orchestrator_credentials\.outcome == 'success'/);
  assert.match(app, /nft-vpc-restore\.mjs stop/);
});

test('database tunnel cleanup stops the check on failure and interruption', async () => {
  const action = await readFile(new URL('../../../.github/actions/verify-nft-database/action.yml', import.meta.url), 'utf8');
  const cleanup = action.split('cleanup_tunnel() {')[1].split('trap cleanup_tunnel EXIT')[0];
  assert.match(cleanup, /kill "\$check_pid"/);
  assert.match(cleanup, /wait "\$check_pid"/);
  assert.match(action, /trap 'exit 1' INT TERM/);
  assert.match(action, /NFT database tunnel exited during \$CHECK_MODE/);
});

test('seed failure injection is opt-in, forces readiness and cannot mark the run successful', async () => {
  const workflow = await readFile(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');
  assert.match(workflow, /fail-seed-verification:\s+description:.*\s+type: boolean\s+default: false/);
  assert.match(workflow, /FORCE_READINESS:.*inputs\.fail-seed-verification == true/);
  assert.match(workflow, /NFT_FAIL_SEED_VERIFICATION: \$\{\{ inputs\.fail-seed-verification == true }}/);
  const marker = workflow.split('\n  marker:\n')[1];
  assert.match(marker, /inputs\.fail-seed-verification != true/);
});
