import assert from 'node:assert/strict';
import {spawnSync} from 'node:child_process';
import {mkdtempSync, readFileSync, rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {test} from 'node:test';

const workflow = readFileSync(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');

test('NFT dispatch defaults to baseline and offers explicit baseline and spike modes', () => {
    assert.match(workflow, /test-type:\n\s+description:.*\n\s+type: choice\n\s+default: baseline\n\s+options:\n\s+- baseline\n\s+- spike/);
    assert.match(workflow, /spike-profile:\n[\s\S]*?type: choice\n\s+default: short\n\s+options:\n\s+- short\n\s+- long/);
    const changes = workflow.split('\n  changes:\n')[1].split('\n  compile-gatling:\n')[0];
    assert.match(changes, /github\.event_name == 'workflow_dispatch'/);
    assert.match(changes, /github\.repository == 'communitiesuk\/prsdb-webapp'/);
    assert.match(changes, /github\.ref == 'refs\/heads\/nft'/);
    assert.doesNotMatch(changes, /pull-requests: read|pulls\//);
    assert.doesNotMatch(workflow, /spike-pr-number|EXPECTED_SPIKE_PR_NUMBER|richmadetech-spike-preparation-redesign/);
});

test('dispatch validates each application SHA and rejects invalid values or spike failure injection', () => {
    const step = workflow.split('      - name: Validate performance dispatch\n')[1].split('\n      - name:')[0];
    const shell = step.split('        run: |\n')[1].split('\n').map(line => line.replace(/^ {10}/, '')).join('\n');
    const sha = 'a'.repeat(40);
    const run = (overrides = {}) => spawnSync('bash', ['-eu', '-c', shell], {
        env: {...process.env, TEST_TYPE: 'baseline', REQUESTED_SPIKE_PROFILE: 'short',
            DIAGNOSTIC_INPUTS: 'false', REQUESTED_APP_SHA: '', GITHUB_SHA: sha, ...overrides}, encoding: 'utf8',
    });
    assert.equal(run().status, 0);
    for (const profile of ['short', 'long']) {
        assert.equal(run({TEST_TYPE: 'spike', REQUESTED_SPIKE_PROFILE: profile}).status, 0);
    }
    assert.equal(run({TEST_TYPE: 'baseline', REQUESTED_SPIKE_PROFILE: 'long', DIAGNOSTIC_INPUTS: 'true'}).status, 0);
    assert.notEqual(run({TEST_TYPE: 'invalid'}).status, 0);
    assert.notEqual(run({TEST_TYPE: 'spike', REQUESTED_SPIKE_PROFILE: 'invalid'}).status, 0);
    assert.notEqual(run({GITHUB_SHA: 'invalid'}).status, 0);
    assert.notEqual(run({REQUESTED_APP_SHA: 'b'.repeat(40)}).status, 0);
    assert.notEqual(run({TEST_TYPE: 'spike', DIAGNOSTIC_INPUTS: 'true'}).status, 0);
});

test('spike is on-demand, propagates its SHA, shares recovery, and never records a baseline marker', t => {
    assert.doesNotMatch(workflow, /Block incompatible historical spike application|historical spike application/);
    const changes = workflow.split('\n  changes:\n')[1].split('\n  compile-gatling:\n')[0];
    assert.match(changes, /id: changes\n\s+if: inputs\.test-type == 'baseline'/);
    assert.match(changes, /id: spike\n\s+if: inputs\.test-type == 'spike'/);
    assert.match(changes, /run: \$\{\{ steps\.(?:spike\.outputs\.run \|\| steps\.changes\.outputs\.run|changes\.outputs\.run \|\| steps\.spike\.outputs\.run) }}/);
    assert.match(changes, /sha: \$\{\{ steps\.(?:spike\.outputs\.sha \|\| steps\.changes\.outputs\.sha|changes\.outputs\.sha \|\| steps\.spike\.outputs\.sha) }}/);
    assert.match(changes, /run=true\\nsha=%s\\nspike=true/);
    const spikeStep = changes.split('      - name: Select spike run\n')[1].split('\n      - ')[0];
    const script = spikeStep.split('        run: ')[1].trim();
    const directory = mkdtempSync(join(tmpdir(), 'nft-spike-workflow-'));
    t.after(() => rmSync(directory, {recursive: true, force: true}));
    const githubOutput = join(directory, 'github-output');
    const output = spawnSync('bash', ['-eu', '-c', script], {
        env: {...process.env, GITHUB_SHA: 'a'.repeat(40), GITHUB_OUTPUT: githubOutput}, encoding: 'utf8',
    });
    assert.equal(output.status, 0, output.stderr);
    assert.match(readFileSync(githubOutput, 'utf8'), /run=true\nsha=a{40}\nspike=true/);
    const marker = workflow.split('\n  marker:\n')[1];
    assert.match(marker, /inputs\.test-type == 'baseline'/);
    assert.match(marker, /needs\.changes\.outputs\.run == 'true'/);
    assert.match(workflow, /needs\.changes\.outputs\.spike == 'true'/);
    assert.match(workflow, /NFT_SPIKE_PROFILE: \$\{\{ inputs\.test-type == 'spike' && inputs\.spike-profile || 'short' \}\}/);
    assert.match(workflow, /concurrency:\n  group: nft-app-service-operation\n/);
    assert.match(workflow, /restore-dataset:[\s\S]*?needs: changes/);
    assert.match(workflow, /performance-tests:[\s\S]*?needs: \[changes, compile-gatling, restore-dataset\]/);
    assert.doesNotMatch(workflow, /workflow_call:|run-spike-tests\.yml|nft-spike-dispatch/);
});

test('spike runs through the single proven lifecycle and lock', () => {
    assert.match(workflow, /concurrency:\n  group: nft-app-service-operation\n/);
    assert.doesNotMatch(workflow, /workflow_call:|run-spike-tests\.yml|nft-spike-dispatch/);
    assert.match(workflow, /id: spike\n[\s\S]*?run=true\\nsha=%s\\nspike=true/);
    assert.match(workflow, /NFT_SPIKE_FIXTURE_MODE: \$\{\{ needs\.changes\.outputs\.spike == 'true' && 'true' \|\| 'false' \}\}/);
    assert.doesNotMatch(workflow, /nft-workload\.mjs/);
});

test('long spike is explicit and carries its profile through preparation and both load stages', () => {
    assert.match(workflow, /NFT_SPIKE_PROFILE: \$\{\{ inputs\.test-type == 'spike' && inputs\.spike-profile \|\| 'short' \}\}/);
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
