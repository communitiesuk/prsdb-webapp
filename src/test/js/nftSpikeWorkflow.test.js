import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {test} from 'node:test';

const workflow = readFileSync(new URL('../../../.github/workflows/run-performance-tests.yml', import.meta.url), 'utf8');

test('spike dispatch is limited to the exact open PR revision and deployed NFT app', () => {
    assert.match(workflow, /spike-pr-number:[\s\S]*?type: number[\s\S]*?default: 0/);
    assert.match(workflow, /workflow_dispatch:communitiesuk\/prsdb-webapp:refs\/heads\/richmadetech-feat\/PDJB-554-spike-load-testing/);
    assert.match(workflow, /case "\$EXPECTED_SPIKE_PR_NUMBER" in[\s\S]*?''\|0\*\|\*\[!0-9\]\*/);
    assert.match(workflow, /pulls\/\$EXPECTED_SPIKE_PR_NUMBER/);
    assert.match(workflow, /\(\.number \| tostring\) == \$expected_pr/);
    assert.match(workflow, /\.head\.ref == "richmadetech-feat\/PDJB-554-spike-load-testing"/);
    assert.match(workflow, /\.head\.sha == \$sha/);
    assert.match(workflow, /\.base\.ref == "feat\/PDJB-553-nft-latency-gates-and-harness-fixes"/);
    assert.match(workflow, /\.base\.sha == "95a7aa8c081d9c29dd921d410a348a7e21b45174"/);
    assert.match(workflow, /Spike runs do not accept force, deliberate-failure or database-resize inputs/);
    assert.match(workflow, /case "\$REQUESTED_APP_SHA" in[\s\S]*?''\|d90b9f2bdbc2ac47835bb08ccd38231bfc41eddd\) ;;/);
});

test('spike runs through the single proven lifecycle and lock', () => {
    assert.match(workflow, /concurrency:\n  group: nft-app-service-operation\n/);
    assert.doesNotMatch(workflow, /workflow_call:|run-spike-tests\.yml|nft-spike-dispatch/);
    assert.match(workflow, /id: spike\n[\s\S]*?run=true\\nsha=d90b9f2bdbc2ac47835bb08ccd38231bfc41eddd\\nspike=true/);
    assert.match(workflow, /NFT_SPIKE_FIXTURE_MODE: \$\{\{ needs\.changes\.outputs\.spike == 'true' && 'true' \|\| 'false' \}\}/);
    assert.match(workflow, /nft-workload\.mjs --check/);
    assert.doesNotMatch(workflow, /nft-workload\.mjs --spike/);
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
    assert.match(workflow, /offboarding\.length !== preparationCount/);
});

test('spike workload records a no-request anchor alongside the measured populations', () => {
    const simulation = readFileSync(new URL(
        '../../gatling/kotlin/uk/gov/communities/prsdb/webapp/performance/BaselineLoadSimulation.kt', import.meta.url,
    ), 'utf8');
    assert.match(simulation, /scenario\("Spike phase anchor"\)[\s\S]*?injectOpen\(atOnceUsers\(1\)\)/);
    assert.match(simulation, /warmup\.andThen\(\*measuredWithAnchor\.toTypedArray\(\)\)/);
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
    assert.match(workflow, /process\.env\.NFT_SPIKE_PROFILE === 'long' \? 112 :\s*\(process\.env\.NFT_SPIKE_FIXTURE_MODE === 'true' \? 52 : 17\)/);
    for (const id of ['exportAgentFixtures', 'exportJointFixtures', 'exportOffboardingFixtures']) {
        assert.match(workflow, new RegExp(`id: ${id}\\n        continue-on-error: true\\n        if: env\\.NFT_SPIKE_FIXTURE_MODE != 'true'`));
    }
});
