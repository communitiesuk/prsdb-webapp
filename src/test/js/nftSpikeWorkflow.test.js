import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {test} from 'node:test';

const workflow = readFileSync(new URL('../../../.github/workflows/run-spike-tests.yml', import.meta.url), 'utf8');
const performanceWorkflow = readFileSync(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');

test('spike workflow is limited to the exact open PR revision and deployed NFT app', () => {
    assert.match(workflow, /workflow_dispatch:/);
    assert.match(workflow, /spike-pr-number:[\s\S]*?required: true[\s\S]*?type: number/);
    assert.match(workflow, /refs\/heads\/richmadetech-feat\/PDJB-554-spike-load-testing/);
    assert.match(workflow, /\.head\.sha == \$sha/);
    assert.match(workflow, /\(\.number \| tostring\) == \$expected_pr/);
    assert.match(workflow, /EXPECTED_SPIKE_PR_NUMBER/);
    assert.match(workflow, /case "\$EXPECTED_SPIKE_PR_NUMBER" in[\s\S]*?0\*\|\*\[!0-9\]\*/);
    assert.match(workflow, /pulls\/\$EXPECTED_SPIKE_PR_NUMBER/);
    assert.match(workflow, /\.head\.ref == "richmadetech-feat\/PDJB-554-spike-load-testing"/);
    assert.match(workflow, /\.base\.ref == "feat\/PDJB-553-nft-latency-gates-and-harness-fixes"/);
    assert.match(workflow, /\.base\.sha == "95a7aa8c081d9c29dd921d410a348a7e21b45174"/);
    assert.match(workflow, /workflow_dispatch:communitiesuk\/prsdb-webapp:refs\/heads\/richmadetech-feat\/PDJB-554-spike-load-testing/);
    assert.match(workflow, /d90b9f2bdbc2ac47835bb08ccd38231bfc41eddd/);
    assert.match(workflow, /nft-workload\.mjs --spike-check/);
    assert.match(workflow, /nft-workload\.mjs --spike/);
});

test('spike uses the existing locked lifecycle and adds isolated spike and recovery stages', () => {
    assert.match(workflow, /group: nft-app-service-operation/);
    assert.match(workflow, /NFT_SPIKE_FIXTURE_MODE: "true"/);
    assert.match(workflow, /nft-gatling\.mjs spikeLoad -- \.\/gradlew gatlingRun --simulation .*SpikeLoadSimulation/);
    assert.match(workflow, /nft-gatling\.mjs spikeRecovery -- \.\/gradlew gatlingRun --simulation .*SpikeRecoverySimulation/);
    assert.match(workflow, /nft-ramp-agent-correctness\.json/);
    assert.match(workflow, /nft-ramp-joint-correctness\.json/);
    assert.match(workflow, /nft-ramp-offboarding-correctness\.json/);
    assert.doesNotMatch(workflow, /nft-vpc-restore\.mjs resize-(?:up|down)/);
    assert.match(workflow, /reset-database:/);
    assert.match(workflow, /restore-maintenance-schedules:/);
    assert.doesNotMatch(workflow, /nft-change-check\.mjs/);
    assert.doesNotMatch(workflow, /name: Record successful NFT head/);
    assert.doesNotMatch(workflow, /resize-database:/);
});

test('registered Performance Tests workflow routes the exact spike branch into the guarded spike lifecycle', () => {
    assert.match(performanceWorkflow, /refs\/heads\/richmadetech-feat\/PDJB-554-spike-load-testing/);
    assert.match(performanceWorkflow, /spike-pr-number:[\s\S]*?type: number[\s\S]*?default: 0/);
    assert.match(performanceWorkflow, /\.head\.sha == \$sha/);
    assert.match(performanceWorkflow, /\(\.number \| tostring\) == \$expected_pr/);
    assert.match(performanceWorkflow, /EXPECTED_SPIKE_PR_NUMBER/);
    assert.match(performanceWorkflow, /case "\$EXPECTED_SPIKE_PR_NUMBER" in[\s\S]*?0\*\|\*\[!0-9\]\*/);
    assert.match(performanceWorkflow, /pulls\/\$EXPECTED_SPIKE_PR_NUMBER/);
    assert.match(performanceWorkflow, /\.head\.ref == "richmadetech-feat\/PDJB-554-spike-load-testing"/);
    assert.match(performanceWorkflow, /\.base\.ref == "feat\/PDJB-553-nft-latency-gates-and-harness-fixes"/);
    assert.match(performanceWorkflow, /\.base\.sha == "95a7aa8c081d9c29dd921d410a348a7e21b45174"/);
    assert.match(performanceWorkflow, /uses: \.\/\.github\/workflows\/run-spike-tests\.yml/);
    assert.ok(performanceWorkflow.includes("spike-pr-number: ${{ format('{0}', inputs.spike-pr-number) }}"));
    assert.match(performanceWorkflow, /steps\.changes\.outputs\.run \|\| steps\.skip_spike\.outputs\.run/);
    assert.match(performanceWorkflow, /id: skip_spike[\s\S]*?run: echo 'run=false'/);
    assert.match(performanceWorkflow, /needs\.changes\.outputs\.run == 'false'/);
    assert.match(performanceWorkflow, /nft-change-check\.mjs/);
    assert.match(performanceWorkflow, /github\.ref == 'refs\/heads\/nft'/);
    assert.match(performanceWorkflow, /format\('nft-spike-dispatch-\{0\}', github\.run_id\)/);
});

test('spike workflow supports a reusable call without changing its separate dispatch identity', () => {
    assert.match(workflow, /workflow_dispatch:/);
    assert.match(workflow, /workflow_call:/);
    assert.match(workflow, /github\.event_name == 'workflow_dispatch'/);
    assert.match(workflow, /spike-pr-number:[\s\S]*?required: true[\s\S]*?type: number/);
});

test('reusable spike PR input is string-typed and remains positive-integer validated', () => {
    assert.match(workflow, /workflow_call:[\s\S]*?spike-pr-number:[\s\S]*?required: true[\s\S]*?type: string/);
    assert.match(workflow, /case "\$EXPECTED_SPIKE_PR_NUMBER" in[\s\S]*?''\|0\*\|\*\[!0-9\]\*/);
});
