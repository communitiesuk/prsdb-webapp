import {appendFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';

export function classifySpikeResult(result) {
  const labels = [];
  if (result.preparation !== 'complete') labels.push('preparation_failed');
  if (result.preparation === 'complete' && result.started === 'false') labels.push('load_not_started');
  if (result.runtime === 'failure' || result.recoveryRuntime === 'failure') {
    labels.push('runtime_or_performance_failure');
  }
  if (result.correctness === 'failure') labels.push('functional_failure');
  if (result.preparation === 'complete' && !['met', 'not_applicable'].includes(result.rate)) {
    labels.push('load_invalid_or_insufficient');
  }
  const hasPerformanceClassification = labels.some(label =>
    ['preparation_failed', 'load_not_started', 'runtime_or_performance_failure', 'functional_failure',
      'load_invalid_or_insufficient'].includes(label));
  if (result.performance === 'failure' && !hasPerformanceClassification) {
    labels.push('unattributed_performance_failure');
  }
  const recovery = [result.reset, result.app, result.qa, result.worker, result.schedules];
  if (result.recoveryAlert === 'failure' || recovery.some(value => value === 'failure' || value === 'cancelled') ||
      (result.recoveryRequired === 'true' && recovery.some(value => value !== 'success'))) {
    labels.push('recovery_failed');
  }
  if (result.started === 'unknown' || result.runtime === 'failure' || result.recoveryRuntime === 'failure' ||
      result.correctness === 'failure' ||
      result.runtime === 'unknown' && result.started === 'true' ||
      result.recoveryRequired === 'unknown' ||
      result.performance === 'failure' && !hasPerformanceClassification) {
    labels.push('inconclusive_attribution');
  }
  return {labels, spike_started: result.started};
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const env = process.env;
  const result = classifySpikeResult({
    preparation: env.PREPARATION || 'failed', started: env.STARTED || 'unknown',
    rate: env.RATE || 'unknown', runtime: env.RUNTIME || 'unknown',
    recoveryRuntime: env.RECOVERY_RUNTIME_EXIT === '0' ? 'success' : env.RECOVERY_RUNTIME_EXIT ? 'failure' : 'unknown',
    performance: env.PERFORMANCE, correctness: env.CORRECTNESS || 'unknown',
    recoveryRequired: env.RECOVERY_REQUIRED || 'unknown', reset: env.RESET, app: env.APP, qa: env.QA,
    worker: env.WORKER, schedules: env.SCHEDULES, recoveryAlert: env.RECOVERY_ALERT,
  });
  const text = `### Spike classification\n\n` +
    `Outcomes: ${result.labels.length ? result.labels.join(', ') : 'no classified failure'}.\n\n` +
    `Spike started: ${result.spike_started}. Labels describe observed gates, not root cause; inspect the independent job outcomes.\n`;
  console.log(text);
  if (env.GITHUB_STEP_SUMMARY) await appendFile(env.GITHUB_STEP_SUMMARY, text);
}
