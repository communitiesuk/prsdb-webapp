import {execFile} from 'node:child_process';
import {appendFile, mkdir, writeFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {promisify} from 'node:util';

const execute = promisify(execFile);
const provenSha = '94c1786b890625061e1e46e78c571cdd1942356b';
const deployedSha = 'd90b9f2bdbc2ac47835bb08ccd38231bfc41eddd';
const temporaryRef = 'refs/heads/feat/PDJB-553-nft-latency-gates-and-harness-fixes';
const spikeRef = 'refs/heads/richmadetech-feat/PDJB-554-spike-load-testing';

export function workloadProvenance(env) {
    const workflowSha = env.GITHUB_SHA;
    const appSha = env.EXPECTED_APP_SHA || workflowSha;
    if (env.GITHUB_EVENT_NAME !== 'workflow_dispatch' || env.GITHUB_REPOSITORY !== 'communitiesuk/prsdb-webapp' ||
        !['refs/heads/nft', temporaryRef].includes(env.GITHUB_REF) ||
        !/^[a-f0-9]{40}$/.test(workflowSha ?? '') || !/^[a-f0-9]{40}$/.test(appSha ?? '')) {
        throw new Error('Unexpected workload selection context');
    }
    const historical = appSha !== workflowSha;
    if (historical && (env.GITHUB_REF !== temporaryRef || appSha !== deployedSha)) {
        throw new Error('No proven workload is approved for this application revision and ref');
    }
    const workloadSha = historical ? provenSha : workflowSha;
    return {workflowSha, workloadSha, appSha};
}

export async function selectWorkload(env, git) {
    const receipt = workloadProvenance(env);
    if ((await git(['rev-parse', 'HEAD'])).trim() !== receipt.workflowSha) throw new Error('Workflow checkout revision changed');
    if (receipt.workloadSha !== receipt.workflowSha) {
        await git(['fetch', '--no-tags', '--depth=1', 'origin', provenSha]);
        await git(['restore', `--source=${provenSha}`, '--worktree', '--', 'src/gatling', 'src/main/resources/messages']);
    }
    return receipt;
}

export function spikeWorkloadProvenance(env) {
    const {GITHUB_SHA: workflowSha, EXPECTED_APP_SHA: appSha} = env;
    if (!['workflow_dispatch', 'workflow_call'].includes(env.GITHUB_EVENT_NAME) ||
        env.GITHUB_REPOSITORY !== 'communitiesuk/prsdb-webapp' ||
        env.GITHUB_REF !== spikeRef || !/^[a-f0-9]{40}$/.test(workflowSha ?? '') ||
        !/^[a-f0-9]{40}$/.test(appSha ?? '')) {
        throw new Error('Unexpected spike workload dispatch context');
    }
    if (appSha !== deployedSha) {
        throw new Error('Spike workload is only approved against the verified NFT application revision');
    }
    return {workflowSha, workloadSha: workflowSha, appSha};
}

export async function selectSpikeWorkload(env, git) {
    const receipt = spikeWorkloadProvenance(env);
    if ((await git(['rev-parse', 'HEAD'])).trim() !== receipt.workflowSha) {
        throw new Error('Spike workflow checkout revision changed');
    }
    await git(['fetch', '--no-tags', '--depth=1', 'origin', deployedSha]);
    await git(['restore', `--source=${deployedSha}`, '--worktree', '--', 'src/main/resources/messages']);
    return receipt;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
    try {
        const git = async args => {
            try {
                return (await execute('git', args, {timeout: 60000})).stdout;
            } catch {
                throw new Error(`Workload git ${args[0]} failed`);
            }
        };
        const spikeMode = ['--spike', '--spike-check'].includes(process.argv[2]);
        const checkOnly = ['--check', '--spike-check'].includes(process.argv[2]);
        const receipt = spikeMode
            ? checkOnly ? spikeWorkloadProvenance(process.env) : await selectSpikeWorkload(process.env, git)
            : checkOnly ? workloadProvenance(process.env) : await selectWorkload(process.env, git);
        const reportName = spikeMode ? 'nft-spike-workload' : 'nft-workload';
        await mkdir('build', {recursive: true});
        await writeFile(`build/${reportName}.json`, `${JSON.stringify(receipt, null, 2)}\n`);
        const summary = Object.entries(receipt).map(([name, sha]) => `${name}: \`${sha}\``).join('\n\n');
        console.log(summary);
        await appendFile(process.env.GITHUB_STEP_SUMMARY, `### NFT ${spikeMode ? 'spike ' : ''}workload provenance\n\n${summary}\n`);
    } catch (error) {
        console.error(`NFT workload selection failed: ${error.message}`);
        process.exitCode = 1;
    }
}
