import assert from 'node:assert/strict';
import {test} from 'node:test';
import {selectSpikeWorkload, selectWorkload} from '../../../scripts/performance-tests/nft-workload.mjs';

const workflowSha = 'a'.repeat(40);
const appSha = 'd90b9f2bdbc2ac47835bb08ccd38231bfc41eddd';
const provenSha = '94c1786b890625061e1e46e78c571cdd1942356b';
const context = {
    GITHUB_EVENT_NAME: 'workflow_dispatch',
    GITHUB_REPOSITORY: 'communitiesuk/prsdb-webapp',
    GITHUB_REF: 'refs/heads/feat/PDJB-553-nft-latency-gates-and-harness-fixes',
    GITHUB_SHA: workflowSha,
    EXPECTED_APP_SHA: appSha,
};

test('only the exact deployed app on the temporary branch selects the proven workload and messages', async () => {
    const calls = [];
    const result = await selectWorkload(context, async args => {
        calls.push(args);
        return args[0] === 'rev-parse' ? `${workflowSha}\n` : '';
    });
    assert.deepEqual(result, {workflowSha, workloadSha: provenSha, appSha});
    assert.deepEqual(calls, [
        ['rev-parse', 'HEAD'],
        ['fetch', '--no-tags', '--depth=1', 'origin', provenSha],
        ['restore', `--source=${provenSha}`, '--worktree', '--', 'src/gatling', 'src/main/resources/messages'],
    ]);
});

test('normal NFT and current-main contracts keep workflow sources unchanged', async () => {
    for (const ref of [context.GITHUB_REF, 'refs/heads/nft']) {
        const calls = [];
        const result = await selectWorkload({...context, GITHUB_REF: ref, EXPECTED_APP_SHA: ''}, async args => {
            calls.push(args);
            return workflowSha;
        });
        assert.deepEqual(result, {workflowSha, workloadSha: workflowSha, appSha: workflowSha});
        assert.deepEqual(calls, [['rev-parse', 'HEAD']]);
    }
});

test('historical selection fails closed for other revisions, refs, repositories, events or git errors', async () => {
    for (const override of [
        {EXPECTED_APP_SHA: 'b'.repeat(40)},
        {GITHUB_REF: 'refs/heads/nft'},
        {GITHUB_REF: 'refs/heads/main'},
        {GITHUB_REPOSITORY: 'someone/fork'},
        {GITHUB_EVENT_NAME: 'push'},
        {GITHUB_SHA: 'invalid'},
    ]) {
        await assert.rejects(selectWorkload({...context, ...override}, async () => workflowSha));
    }
    await assert.rejects(selectWorkload(context, async () => 'b'.repeat(40)));
    await assert.rejects(selectWorkload(context, async args => {
        if (args[0] !== 'rev-parse') throw new Error('git failed');
        return workflowSha;
    }));
});

test('spike workload uses the exact guarded PR sources with message resources from the verified deployed app', async () => {
    const spikeContext = {
        GITHUB_EVENT_NAME: 'workflow_dispatch',
        GITHUB_REPOSITORY: 'communitiesuk/prsdb-webapp',
        GITHUB_REF: 'refs/heads/richmadetech-feat/PDJB-554-spike-load-testing',
        GITHUB_SHA: workflowSha,
        EXPECTED_APP_SHA: appSha,
    };
    const calls = [];
    const result = await selectSpikeWorkload(spikeContext, async args => {
        calls.push(args);
        return `${workflowSha}\n`;
    });

    assert.deepEqual(result, {workflowSha, workloadSha: workflowSha, appSha});
    assert.deepEqual(calls, [
        ['rev-parse', 'HEAD'],
        ['fetch', '--no-tags', '--depth=1', 'origin', appSha],
        ['restore', `--source=${appSha}`, '--worktree', '--', 'src/main/resources/messages'],
    ]);
});

test('spike workload accepts the registered Performance Tests reusable call without replacing spike sources', async () => {
    const spikeContext = {
        GITHUB_EVENT_NAME: 'workflow_call',
        GITHUB_REPOSITORY: 'communitiesuk/prsdb-webapp',
        GITHUB_REF: 'refs/heads/richmadetech-feat/PDJB-554-spike-load-testing',
        GITHUB_SHA: workflowSha,
        EXPECTED_APP_SHA: appSha,
    };
    const calls = [];
    const result = await selectSpikeWorkload(spikeContext, async args => {
        calls.push(args);
        return `${workflowSha}\n`;
    });

    assert.deepEqual(result, {workflowSha, workloadSha: workflowSha, appSha});
    assert.deepEqual(calls, [
        ['rev-parse', 'HEAD'],
        ['fetch', '--no-tags', '--depth=1', 'origin', appSha],
        ['restore', `--source=${appSha}`, '--worktree', '--', 'src/main/resources/messages'],
    ]);
});

test('spike workload rejects other app revisions and unapproved dispatch contexts', async () => {
    const spikeContext = {
        GITHUB_EVENT_NAME: 'workflow_dispatch',
        GITHUB_REPOSITORY: 'communitiesuk/prsdb-webapp',
        GITHUB_REF: 'refs/heads/richmadetech-feat/PDJB-554-spike-load-testing',
        GITHUB_SHA: workflowSha,
        EXPECTED_APP_SHA: appSha,
    };
    for (const override of [
        {EXPECTED_APP_SHA: workflowSha},
        {EXPECTED_APP_SHA: ''},
        {GITHUB_REF: 'refs/heads/nft'},
        {GITHUB_REF: 'refs/pull/42/merge'},
        {GITHUB_REPOSITORY: 'someone/fork'},
        {GITHUB_EVENT_NAME: 'push'},
        {GITHUB_SHA: 'invalid'},
    ]) {
        await assert.rejects(selectSpikeWorkload({...spikeContext, ...override}, async () => workflowSha));
    }
    await assert.rejects(selectSpikeWorkload(spikeContext, async () => 'b'.repeat(40)));
    await assert.rejects(selectSpikeWorkload(spikeContext, async () => {
        throw new Error('git failed');
    }));
});
