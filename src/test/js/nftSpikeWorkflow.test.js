import assert from 'node:assert/strict';
import {spawnSync} from 'node:child_process';
import {readFileSync} from 'node:fs';
import {test} from 'node:test';

const workflow = readFileSync(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');

test('spike dispatch is limited to the exact open PR and matching application revision', () => {
    assert.match(workflow, /spike-pr-number:[\s\S]*?type: number[\s\S]*?default: 0/);
    assert.match(workflow, /github\.repository == 'communitiesuk\/prsdb-webapp'/);
    assert.match(workflow, /github\.ref == 'refs\/heads\/richmadetech-spike-preparation-redesign'/);
    assert.match(workflow, /case "\$EXPECTED_SPIKE_PR_NUMBER" in[\s\S]*?''\|0\*\|\*\[!0-9\]\*/);
    assert.match(workflow, /pulls\/\$EXPECTED_SPIKE_PR_NUMBER/);
    assert.match(workflow, /\(\.number \| tostring\) == \$expected_pr/);
    assert.match(workflow, /\.head\.ref == "richmadetech-spike-preparation-redesign"/);
    assert.match(workflow, /\.head\.sha == \$sha/);
    assert.match(workflow, /\.base\.ref == "feat\/PDJB-553-nft-latency-gates-and-harness-fixes"/);
    assert.match(workflow, /\.base\.sha == "da19176e61154f3a8325bfd924b3412d61cd538a"/);
    assert.match(workflow, /Spike runs do not accept force or deliberate-failure inputs/);
    assert.match(workflow, /\[\[ -n "\$REQUESTED_APP_SHA" && "\$REQUESTED_APP_SHA" != "\$GITHUB_SHA" \]\]/);
    const changes = workflow.split('\n  changes:\n')[1].split('\n  compile-gatling:\n')[0];
    assert.match(changes, /pull-requests: read/);
    assert.doesNotMatch(changes, /pulls\/2575/);
});

test('spike authorization fails closed for invalid PR, diagnostics, profile and app revision', () => {
    const step = workflow.split('      - name: Authorise performance dispatch\n')[1].split('\n      - name:')[0];
    const shell = step.split('        run: |\n')[1].split('\n').map(line => line.replace(/^ {10}/, '')).join('\n');
    const sha = 'a'.repeat(40);
    const pr = {
        number: 2607, state: 'open', merged: false, merged_at: null,
        head: {ref: 'richmadetech-spike-preparation-redesign', sha, repo: {full_name: 'communitiesuk/prsdb-webapp'}},
        base: {ref: 'feat/PDJB-553-nft-latency-gates-and-harness-fixes',
            sha: 'da19176e61154f3a8325bfd924b3412d61cd538a', repo: {full_name: 'communitiesuk/prsdb-webapp'}},
    };
    const run = (overrides = {}, response = pr) => spawnSync('bash', ['-eu', '-c', `
      gh() { printf '%s' "$MOCK_RESPONSE"; }
      ${shell}
    `], {env: {...process.env, GITHUB_REPOSITORY: 'communitiesuk/prsdb-webapp', GITHUB_SHA: sha,
        EXPECTED_SPIKE_PR_NUMBER: '2607', DIAGNOSTIC_INPUTS: 'false', REQUESTED_APP_SHA: '',
        REQUESTED_SPIKE_PROFILE: 'long', MOCK_RESPONSE: JSON.stringify(response), ...overrides}, encoding: 'utf8'});
    assert.equal(run().status, 0);
    assert.notEqual(run({DIAGNOSTIC_INPUTS: 'true'}).status, 0);
    assert.notEqual(run({REQUESTED_SPIKE_PROFILE: 'invalid'}).status, 0);
    assert.notEqual(run({EXPECTED_SPIKE_PR_NUMBER: '0'}).status, 0);
    assert.notEqual(run({REQUESTED_APP_SHA: 'b'.repeat(40)}).status, 0);
    assert.notEqual(run({}, {...pr, state: 'closed'}).status, 0);
    assert.notEqual(run({}, {...pr, head: {...pr.head, sha: 'b'.repeat(40)}}).status, 0);
    assert.notEqual(run({}, {...pr, head: {...pr.head, ref: 'richmadetech-feat/PDJB-554-spike-load-testing'}}).status, 0);
    assert.notEqual(run({}, {...pr, base: {...pr.base, sha: 'b'.repeat(40)}}).status, 0);
});

test('spike dispatch is blocked before mutation until the current workload is approved for deployment', () => {
    const gate = workflow.indexOf('name: Block incompatible historical spike application');
    const compile = workflow.indexOf('  compile-gatling:');
    assert.ok(gate > 0 && gate < compile);
    assert.match(workflow.slice(gate, compile), /if: github\.ref == 'refs\/heads\/richmadetech-spike-preparation-redesign'/);
    assert.match(workflow.slice(gate, compile), /exit 1/);
});

test('spike runs through the single proven lifecycle and lock', () => {
    assert.match(workflow, /concurrency:\n  group: nft-app-service-operation\n/);
    assert.doesNotMatch(workflow, /workflow_call:|run-spike-tests\.yml|nft-spike-dispatch/);
    assert.match(workflow, /id: spike\n[\s\S]*?run=true\\nsha=%s\\nspike=true/);
    assert.match(workflow, /NFT_SPIKE_FIXTURE_MODE: \$\{\{ needs\.changes\.outputs\.spike == 'true' && 'true' \|\| 'false' \}\}/);
    assert.doesNotMatch(workflow, /nft-workload\.mjs/);
});

test('long spike is explicit and carries its profile through preparation and both load stages', () => {
    assert.match(workflow, /spike-profile:[\s\S]*?type: choice[\s\S]*?default: short[\s\S]*?- short[\s\S]*?- long/);
    assert.match(workflow, /REQUESTED_SPIKE_PROFILE: \$\{\{ inputs\.spike-profile \}\}/);
    assert.match(workflow, /NFT_SPIKE_PROFILE: \$\{\{ inputs\.spike-profile \}\}/);
    assert.match(workflow, /-Dgatling\.spike\.profile="\$NFT_SPIKE_PROFILE"/);
    assert.match(workflow, /NFT_SPIKE_PROFILE == 'long' && 111 \|\|/);
    assert.match(workflow, /NFT_SPIKE_PROFILE == 'long' && 139 \|\|/);
    assert.match(workflow, /gatling\.basic\.maxIterations=.*139/);
    assert.match(workflow, /const concurrentCount = process\.env\.NFT_SPIKE_PROFILE === 'long' \? 112 : 52;/);
    assert.match(workflow, /const preparationCount = concurrentCount \+ 28;/);
    assert.doesNotMatch(workflow, /offboarding/i);
});

test('spike workload records a no-request anchor alongside the measured populations', () => {
    const simulation = readFileSync(new URL(
        '../../gatling/kotlin/uk/gov/communities/prsdb/webapp/performance/BaselineLoadSimulation.kt', import.meta.url,
    ), 'utf8');
    assert.match(simulation, /scenario\("Spike phase anchor"\)[\s\S]*?injectOpen\(atOnceUsers\(1\)\)/);
    assert.match(simulation, /warmup\.andThen\(\*measuredWithAnchor\.toTypedArray\(\)\)/);
});

test('spike checks protected team access before bulk preparation and stops on preparation failure', () => {
    const preflight = workflow.indexOf('id: spikePreparationPreflight');
    const bulk = workflow.indexOf('id: prepareRampTeam');
    assert.ok(preflight > 0 && preflight < bulk);
    assert.match(workflow, /spikePreparationPreflight -- .*SpikePreparationPreflightSimulation/s);
    for (const id of ['exportRampTeamPreparation', 'prepareRampTeam', 'exportRampTeam', 'exportRampAgents',
        'prepareRampAgents', 'exportRampAgentAccess', 'exportRampJoint', 'prepareRampJoint', 'exportRampJointAcceptance']) {
        assert.match(workflow, new RegExp(`id: ${id}\\n        continue-on-error: \\$\\{\\{ env\\.NFT_SPIKE_FIXTURE_MODE != 'true' \\}\\}`));
    }
});

test('long spike checks approved immutable release identity before restore and immediately before load', () => {
    assert.match(workflow, /NFT_SPIKE_RESTORE_CONTRACT: \$\{\{ vars\.NFT_SPIKE_RESTORE_CONTRACT \}\}/);
    assert.ok(workflow.indexOf('id: resolve_restore') < workflow.indexOf('pause-maintenance'));
    assert.ok(workflow.indexOf('id: validateSpikeContract') < workflow.indexOf('id: spikePhases'));
    assert.match(workflow, /check-spike-contract/);
    assert.doesNotMatch(workflow, /check-spike-window|validateSpikeWindow/);
});

test('spike result remains visible when compilation, restore or recovery fails', () => {
    assert.match(workflow, /spike-run-result:[\s\S]*?needs: \[changes, compile-gatling, restore-dataset, performance-tests, maintenance-recovery-required, stop-writers-for-reset, reset-database, restore-app-after-database-reset, restore-async-after-database-reset, restore-maintenance-schedules\]/);
    assert.match(workflow, /spike-run-result:[\s\S]*?if: always\(\) && needs\.changes\.outputs\.spike == 'true'/);
    assert.match(workflow, /Preparation: \$preparation; spike started: \$started/);
    assert.match(workflow, /Compile: \$COMPILE; restore: \$RESTORE; performance: \$PERFORMANCE; recovery: \$RECOVERY/);
    assert.match(workflow, /APP: \$\{\{ needs\.restore-app-after-database-reset\.result \}\}/);
    assert.match(workflow, /WORKER: \$\{\{ needs\.restore-async-after-database-reset\.result \}\}/);
    assert.match(workflow, /QA: \$\{\{ needs\.restore-app-after-database-reset\.outputs\.qa \}\}/);
    assert.match(workflow, /nft-spike-result\.mjs/);
    assert.match(workflow, /performance-tests:[\s\S]*?timeout-minutes: 180/);
    assert.match(workflow, /spike-rate: \$\{\{ steps\.spikePhases\.outputs\.spike_rate \}\}/);
    assert.match(workflow, /RECOVERY_RUNTIME_EXIT: \$\{\{ needs\.performance-tests\.outputs\.spike-recovery-exit \}\}/);
    assert.match(workflow, /NFT_PREPARATION_RECEIPT/);
});

test('spike summary describes the selected peak and full-shape paid mix', () => {
    assert.match(workflow, /if \[\[ "\$NFT_SPIKE_PROFILE" == "long" \]\]; then[\s\S]*?15 minutes at 6x[\s\S]*?2,038 new and 874 returning[\s\S]*?else[\s\S]*?five minutes at 6x[\s\S]*?946 new and 406 returning/);
});

test('spike mode swaps only the load phase and reserved correctness allocations', () => {
    assert.match(workflow, /id: rampedJourneys[\s\S]*?env\.NFT_SPIKE_FIXTURE_MODE != 'true'/);
    assert.match(workflow, /id: spikePhases[\s\S]*?env\.NFT_SPIKE_FIXTURE_MODE == 'true'/);
    assert.match(workflow, /nft-gatling\.mjs spikeLoad -- \.\/gradlew gatlingRun --simulation .*SpikeLoadSimulation/);
    assert.match(workflow, /nft-gatling\.mjs spikeRecovery -- \.\/gradlew gatlingRun --simulation .*SpikeRecoverySimulation/);
    assert.match(workflow, /-Dgatling\.spike\.linkedRegistrationSubject="urn:fdc:gov\.uk:2026:PERF-SPIKE-LINKED-\$\{GITHUB_RUN_ID\}-\$\{GITHUB_RUN_ATTEMPT\}"/);
    assert.match(workflow, /id: validateSpikeAgentFixtures[\s\S]*?nft-ramp-agent-correctness\.json/);
    assert.match(workflow, /id: validateSpikeJointFixtures[\s\S]*?nft-ramp-joint-correctness\.json/);
    for (const id of ['exportAgentFixtures', 'exportJointFixtures']) {
        assert.match(workflow, new RegExp(`id: ${id}\\n        continue-on-error: true\\n        if: env\\.NFT_SPIKE_FIXTURE_MODE != 'true'`));
    }
});
