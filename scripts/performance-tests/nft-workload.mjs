import {execFile} from 'node:child_process';
import {appendFile, mkdir, writeFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {promisify} from 'node:util';

const execute = promisify(execFile);
const provenSha = '94c1786b890625061e1e46e78c571cdd1942356b';
const deployedSha = 'd90b9f2bdbc2ac47835bb08ccd38231bfc41eddd';
const temporaryRef = 'refs/heads/feat/PDJB-553-nft-latency-gates-and-harness-fixes';
const spikeRef = 'refs/heads/richmadetech-feat/PDJB-554-spike-load-testing';
const performanceSources = 'src/gatling/kotlin/uk/gov/communities/prsdb/webapp/performance';
// Spike sources and deployed-app label fixes layered onto the proven workload.
export const spikeWorkloadFiles = [
  'BaselineLoadSimulation.kt',
  'OrganisationOperationsJourney.kt',
  'OrganisationProfileJourney.kt',
  'OrganisationRegistrationJourney.kt',
  'RampScheduleTests.kt',
  'RegistrationFixture.kt',
  'RegistrationFixtureTests.kt',
  'SpikeLoadProfile.kt',
].map(file => `${performanceSources}/${file}`);

export function workloadProvenance(env) {
  const workflowSha = env.GITHUB_SHA;
  const appSha = env.EXPECTED_APP_SHA || workflowSha;
  if (env.GITHUB_EVENT_NAME !== 'workflow_dispatch' || env.GITHUB_REPOSITORY !== 'communitiesuk/prsdb-webapp' ||
    !['refs/heads/nft', temporaryRef, spikeRef].includes(env.GITHUB_REF) ||
    !/^[a-f0-9]{40}$/.test(workflowSha ?? '') || !/^[a-f0-9]{40}$/.test(appSha ?? '')) {
    throw new Error('Unexpected workload selection context');
  }
  const spike = env.GITHUB_REF === spikeRef;
  const historical = appSha !== workflowSha;
  if ((historical || spike) && (env.GITHUB_REF === 'refs/heads/nft' || appSha !== deployedSha)) {
    throw new Error('No proven workload is approved for this application revision and ref');
  }
  const workloadSha = historical ? provenSha : workflowSha;
  return spike ? {workflowSha, workloadSha, spikeSourcesSha: workflowSha, appSha} : {workflowSha, workloadSha, appSha};
}

export async function selectWorkload(env, git) {
  const receipt = workloadProvenance(env);
  if ((await git(['rev-parse', 'HEAD'])).trim() !== receipt.workflowSha) throw new Error('Workflow checkout revision changed');
  if (receipt.workloadSha !== receipt.workflowSha) {
    await git(['fetch', '--no-tags', '--depth=1', 'origin', provenSha]);
    await git(['restore', `--source=${provenSha}`, '--worktree', '--', 'src/gatling', 'src/main/resources/messages']);
  }
  if (receipt.spikeSourcesSha) {
    await git(['restore', `--source=${receipt.spikeSourcesSha}`, '--worktree', '--', ...spikeWorkloadFiles]);
  }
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
    const receipt = process.argv[2] === '--check' ? workloadProvenance(process.env) : await selectWorkload(process.env, git);
    await mkdir('build', {recursive: true});
    await writeFile('build/nft-workload.json', `${JSON.stringify(receipt, null, 2)}\n`);
    const summary = Object.entries(receipt).map(([name, sha]) => `${name}: \`${sha}\``).join('\n\n');
    console.log(summary);
    await appendFile(process.env.GITHUB_STEP_SUMMARY, `### NFT workload provenance\n\n${summary}\n`);
  } catch (error) {
    console.error(`NFT workload selection failed: ${error.message}`);
    process.exitCode = 1;
  }
}
