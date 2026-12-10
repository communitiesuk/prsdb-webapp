import {execFile} from 'node:child_process';
import {promisify} from 'node:util';
import {mkdtemp, readFile, rm, stat, statfs, writeFile} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import {join, resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
import {account, awsCommand, isSharedSeedCertificateKey, region, requireCondition} from './nft-shared.mjs';

const execute = promisify(execFile);
const bucket = 'prsdb-seed-data-nft';
const key = 'seed-data.dump';
const postgresImage = 'postgres:16';
const database = 'prsdb';
const ownedStatementTimeout = '-c statement_timeout=900000';

function runApplicationName(env) {
  requireCondition(/^[1-9]\d{0,19}$/.test(env.GITHUB_RUN_ID ?? '') &&
    /^[1-9]\d{0,7}$/.test(env.GITHUB_RUN_ATTEMPT ?? ''), 'Invalid NFT database run identity');
  return `nft-run-${env.GITHUB_RUN_ID}-${env.GITHUB_RUN_ATTEMPT}`;
}

function nonNegativeInteger(env, name, defaultValue) {
  const value = env[name] || String(defaultValue);
  requireCondition(/^\d+$/.test(value), `${name} must be a non-negative integer`);
  const parsed = Number(value);
  requireCondition(Number.isSafeInteger(parsed), `${name} must be a non-negative integer`);
  return parsed;
}

function datasetRequirements(env) {
  return {
    minimumCompleted: nonNegativeInteger(env, 'NFT_SEED_PROPERTIES', 2450000),
    minimumIncomplete: nonNegativeInteger(env, 'NFT_SEED_INCOMPLETE_PROPERTIES', 272223),
    minimumFreeAddresses: nonNegativeInteger(env, 'NFT_LOAD_MINIMUM_FREE_ADDRESSES', 1),
  };
}

export function commandFailure(command, error) {
  const safeCommand = ['docker', 'aws', './gradlew'].includes(command) ? command : 'command';
  const status = Number.isSafeInteger(error.code) ? error.code :
    ['ETIMEDOUT', 'ENOENT'].includes(error.code) ? error.code : 'unknown';
  const stderr = typeof error.stderr === 'string' ? error.stderr : '';
  let category = 'unknown';
  if (error.killed || error.code === 'ETIMEDOUT') category = 'timeout or termination';
  else if (/canceling statement due to statement timeout/i.test(stderr)) category = 'statement timeout';
  else if (/server closed the connection unexpectedly|connection to server.*(?:lost|closed)|could not connect to server|connection refused/i.test(stderr)) {
    category = 'connection lost';
  }
  const signal = ['SIGTERM', 'SIGKILL'].includes(error.signal) ? `, signal ${error.signal}` : '';
  return new Error(`${safeCommand} failed (status ${status}${signal}, ${category})`);
}

async function run(command, args, options = {}) {
  try {
    return await execute(command, args, {
      ...options,
      timeout: options.timeout ?? 3600000,
      maxBuffer: options.maxBuffer ?? 4 * 1024 * 1024,
    });
  } catch (error) {
    throw commandFailure(command, error);
  }
}

async function timedStage(name, operation, log) {
  const started = Date.now();
  const elapsed = () => ((Date.now() - started) / 1000).toFixed(1);
  const report = message => log(`${new Date().toISOString()} ${name}: ${message}`);
  report('started');
  const heartbeat = setInterval(() => report(`still running (${elapsed()}s elapsed)`), 60000);
  heartbeat.unref();
  try {
    const result = await operation();
    report(`completed in ${elapsed()}s`);
    return result;
  } catch (error) {
    report(`failed after ${elapsed()}s`);
    throw error;
  } finally {
    clearInterval(heartbeat);
  }
}

function postgresEnvironment(env = process.env) {
  requireCondition(env.FLYWAY_USER && env.FLYWAY_PASSWORD, 'NFT database credentials are required');
  requireCondition(
    env.FLYWAY_URL === 'jdbc:postgresql://localhost:5432/prsdb',
    'NFT database must be accessed through the local SSM tunnel',
  );
  const environment = {
    PGPASSWORD: env.FLYWAY_PASSWORD,
    PGHOST: '127.0.0.1',
    PGPORT: '5432',
    PGUSER: env.FLYWAY_USER,
    PGDATABASE: database,
  };
  if (env.NFT_DB_RUN_OWNED === 'true') environment.PGAPPNAME = runApplicationName(env);
  return environment;
}

function fixtureQueryEnvironment(env) {
  const spikeMode = env.NFT_SPIKE_FIXTURE_MODE ?? 'false';
  requireCondition(spikeMode === 'true' || spikeMode === 'false', 'Invalid NFT spike fixture mode');
  const profile = env.NFT_SPIKE_PROFILE ?? 'short';
  requireCondition(profile === 'short' || profile === 'long', 'Invalid NFT spike profile');
  requireCondition(profile !== 'long' || spikeMode === 'true', 'Long spike profile requires spike fixture mode');
  return {
    spikeMode: spikeMode === 'true',
    longProfile: profile === 'long',
    environment: {
      ...postgresEnvironment(env),
      PGOPTIONS: `-c default_transaction_read_only=on${spikeMode === 'true' ? ' -c prsdb.spike_fixture_mode=on' : ''}` +
        `${profile === 'long' ? ' -c prsdb.spike_profile=long' : ''}`,
    },
  };
}

async function downloadDump({bucket: objectBucket, key: objectKey, versionId, ifMatch, destinationPath}) {
  const args = [
    's3api',
    'get-object',
    '--region',
    region,
    '--no-cli-pager',
    '--bucket',
    objectBucket,
    '--key',
    objectKey,
  ];
  if (versionId) args.push('--version-id', versionId);
  else args.push('--if-match', ifMatch);
  args.push(destinationPath);
  await run('aws', args);
}

function postgresDockerArgs(environment, volumeArgs, postgresArgs) {
  return [
    'run',
    '--rm',
    '--network',
    'host',
    ...Object.entries(environment).flatMap(([name]) => ['--env', name]),
    ...volumeArgs,
    postgresImage,
    ...postgresArgs,
  ];
}

async function inspectArchive(archivePath) {
  await run('docker', postgresDockerArgs({}, ['--volume', `${archivePath}:/seed-data.dump:ro`], [
    'pg_restore',
    '--list',
    '/seed-data.dump',
  ]));
}

async function runPsql(environment, sql, executeCommand = run) {
  const bounded = environment.PGAPPNAME
    ? {...environment, PGOPTIONS: [environment.PGOPTIONS, ownedStatementTimeout].filter(Boolean).join(' ')}
    : environment;
  const {stdout} = await executeCommand('docker', postgresDockerArgs(bounded, [], [
    'psql',
    '--no-psqlrc',
    '--set',
    'ON_ERROR_STOP=1',
    '--tuples-only',
    '--no-align',
    '--command',
    sql,
  ]), {env: {...process.env, ...bounded}});
  return stdout.trim();
}

export async function restoreDatabase(archivePath, environment, executeCommand = run) {
  await runPsql(environment, 'DROP SCHEMA public CASCADE; CREATE SCHEMA public AUTHORIZATION CURRENT_USER;', executeCommand);
  await executeCommand('docker', postgresDockerArgs(environment, ['--volume', `${archivePath}:/seed-data.dump:ro`], [
    'pg_restore',
    '--jobs=4',
    '--clean',
    '--if-exists',
    '--exit-on-error',
    '--no-owner',
    '--no-acl',
    '--dbname',
    database,
    '/seed-data.dump',
  ]), {env: {...process.env, ...environment}});
}

async function migrateDatabase(env = process.env) {
  await run('./gradlew', ['flywayMigrate', 'flywayValidate', '--no-daemon', '--console=plain'], {
    cwd: process.cwd(),
    env: {...env, FLYWAY_LOCATIONS: 'filesystem:src/main/resources/db/migrations'},
  });
}

export async function verifyDatabase(environment, requirements, executeCommand = run, log = console.log) {
  await timedStage('Analyze dataset', () => runPsql(environment, 'ANALYZE;', executeCommand), log);
  return verifyDatasetCounts(environment, requirements, executeCommand, log);
}

async function verifyDatasetCounts(environment, requirements, executeCommand, log) {
  const sql = await readFile(new URL('../../src/main/resources/data-nft-seed-verify.sql', import.meta.url), 'utf8');
  const counts = await timedStage('Verify dataset counts', () => runPsql(
    {...environment, PGOPTIONS: '-c default_transaction_read_only=on'},
    sql,
    executeCommand,
  ), log);
  const values = counts.split('|').map(Number);
  requireCondition(
    values.length === 11 && values.every(value => Number.isSafeInteger(value) && value >= 0),
    'Restored dataset verification returned malformed counts',
  );
  const [completed, incomplete, fixtureLandlord, lookupAddresses, freeAddresses] = values;
  requireCondition(
    values.slice(5, 10).every(count => count === 0) && values[10] === 2,
    'Restored dataset has overlapping, duplicate, invalid or ambiguous incomplete allocations, or an incomplete schema',
  );
  requireCondition(
    completed >= requirements.minimumCompleted,
    'Restored dataset has fewer completed registrations than expected',
  );
  requireCondition(
    incomplete >= requirements.minimumIncomplete,
    'Restored dataset has fewer incomplete registrations than expected',
  );
  requireCondition(fixtureLandlord > 0, 'Required Gatling landlord is missing from the restored dataset');
  requireCondition(lookupAddresses >= 5, 'Required unambiguous performance lookup addresses are missing from the restored dataset');
  requireCondition(
    freeAddresses >= requirements.minimumFreeAddresses,
    'Restored dataset has too few eligible free addresses for registration journeys',
  );
  return {completed, incomplete, lookupAddresses, freeAddresses};
}

export async function verifyInitializedDataset({
  aws = awsCommand, env = process.env, executeCommand = run, log = console.log,
} = {}) {
  const environment = postgresEnvironment(env);
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const counts = await verifyDatasetCounts(environment, datasetRequirements(env), executeCommand, log);
  log(`Post-start fixtures verified read-only: ${JSON.stringify(counts)}; no startup SQL or migrations executed.`);
  return counts;
}

export async function loadSeededDataset(config, {
  aws = awsCommand,
  download = downloadDump,
  inspectArchive: inspect = inspectArchive,
  restoreDatabase: restore = restoreDatabase,
  migrateDatabase: migrate = migrateDatabase,
  verifyDatabase: verify = verifyDatabase,
  createTempDir = prefix => mkdtemp(join(tmpdir(), prefix)),
  removeTempDir = directory => rm(directory, {recursive: true, force: true}),
  fileStat = stat,
  fileStatFs = statfs,
  env = process.env,
  log = console.log,
} = {}) {
  requireCondition(config?.target === 'nft', 'Seed dump loading is NFT only');
  requireCondition(config.account === account, 'Unexpected NFT AWS account configuration');
  requireCondition(config.bucket === bucket && config.key === key, 'Unexpected NFT seed dump location');
  const requirements = datasetRequirements(env);
  const environment = postgresEnvironment(env);
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');

  const metadata = await aws('s3api', 'head-object', {Bucket: bucket, Key: key});
  const size = Number(metadata.ContentLength);
  const etag = metadata.ETag;
  const versionId = metadata.VersionId && metadata.VersionId !== 'null' ? metadata.VersionId : undefined;
  requireCondition(Number.isSafeInteger(size) && size > 0 && etag, 'NFT seed dump is empty or missing');

  const temporaryDirectory = await createTempDir('nft-seed-dump-');
  const archivePath = resolve(temporaryDirectory, 'seed-data.dump');
  try {
    const disk = await fileStatFs(temporaryDirectory);
    const availableBytes = disk.bavail * disk.bsize;
    requireCondition(availableBytes >= size, 'Insufficient runner disk space for NFT seed dump');

    await timedStage('Download seed dump', () => download({
      bucket,
      key,
      versionId,
      ifMatch: versionId ? undefined : etag,
      destinationPath: archivePath,
    }), log);
    const archive = await fileStat(archivePath);
    requireCondition(archive.size === size, 'Downloaded NFT seed dump size does not match S3 metadata');
    await timedStage('Inspect PostgreSQL archive', () => inspect(archivePath), log);
    log(`Validated NFT seed dump archive: ${size} bytes.`);

    await timedStage('Restore database (4 workers)', () => restore(archivePath, environment), log);
    await timedStage('Apply Flyway migrations', () => migrate(env), log);
    const counts = await timedStage('Verify dataset', () => verify(environment, requirements), log);
    if (counts) {
      log(
        `Restored dataset counts: ${counts.completed} completed, ${counts.incomplete} incomplete, ` +
          `${counts.lookupAddresses} reserved lookup addresses, ${counts.freeAddresses} free eligible addresses.`,
      );
    }

    return {object: {versionId, etag, size}, counts};
  } finally {
    await removeTempDir(temporaryDirectory);
  }
}

export async function migrateAndVerifySeededDataset({
  aws = awsCommand, env = process.env, migrate = migrateDatabase, verify = verifyDatabase,
  afterMigrate = async () => {}, log = console.log,
} = {}) {
  const environment = postgresEnvironment(env);
  const requirements = datasetRequirements(env);
  const injectFailure = env.NFT_FAIL_SEED_VERIFICATION ?? 'false';
  requireCondition(['true', 'false'].includes(injectFailure), 'Invalid seed verification failure setting');
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  await timedStage('Apply Flyway migrations', () => migrate(env), log);
  await afterMigrate();
  const counts = await timedStage('Verify dataset', async () => {
    const result = await verify(environment, requirements);
    requireCondition(injectFailure !== 'true', 'Deliberate seed verification failure requested');
    return result;
  }, log);
  log(`Restored dataset counts: ${JSON.stringify(counts)}; free address count excludes completed and incomplete allocations.`);
  return counts;
}

export async function cleanupOwnedDatabaseSessions({
  aws = awsCommand, env = process.env, executeCommand = run, log = console.log,
} = {}) {
  requireCondition(env.NFT_DB_RUN_OWNED === 'true', 'NFT database run identity is required');
  const owner = runApplicationName(env);
  const environment = {...postgresEnvironment(env), PGAPPNAME: `nft-cleanup-${env.GITHUB_RUN_ID}-${env.GITHUB_RUN_ATTEMPT}`};
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const owned = `application_name = '${owner}' AND usename = current_user AND datname = current_database() ` +
    "AND backend_type = 'client backend' AND pid <> pg_backend_pid()";
  const parseCount = value => {
    requireCondition(/^\d+$/.test(value) && Number.isSafeInteger(Number(value)), 'Invalid database session count');
    return Number(value);
  };
  const count = parseCount(await runPsql(environment, `SELECT count(*) FROM pg_stat_activity WHERE ${owned};`, executeCommand));
  requireCondition(count <= 100, 'Too many owned database sessions; manual recovery required');
  const failures = parseCount(await runPsql(environment,
    `SELECT count(*) FROM (SELECT pg_terminate_backend(pid, 5000) AS terminated FROM pg_stat_activity WHERE ${owned}) ` +
    'AS terminated_sessions WHERE terminated IS NOT TRUE;', executeCommand));
  requireCondition(failures === 0, 'Could not terminate every owned database session');
  const remaining = parseCount(await runPsql(environment,
    "SELECT count(*) FROM pg_stat_activity WHERE (backend_type = 'client backend' OR backend_type IS NULL) " +
    'AND datname = current_database() AND pid <> pg_backend_pid();', executeCommand));
  requireCondition(remaining === 0, 'Database client sessions remain; refusing reset');
  log('Owned database sessions terminated; no other database client sessions remain.');
}

export async function verifyQaFixtures({
  aws = awsCommand, env = process.env, executeCommand = run, log = console.log,
} = {}) {
  const environment = {...postgresEnvironment(env), PGOPTIONS: '-c default_transaction_read_only=on'};
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const sql = await readFile(new URL('../../src/main/resources/data-nft-qa-verify.sql', import.meta.url), 'utf8');
  const result = await runPsql(environment, sql, executeCommand);
  const counts = result.split('|').map(Number);
  requireCondition(
    counts.length === 6 && counts.every(Number.isSafeInteger) &&
      counts.slice(0, 5).every((count, index) => count === [26, 0, 0, 2, 0][index]) && counts[5] > 0,
    'QA fixture verification failed: expected 26 exact properties with address, registration and landlord links, ' +
      'two organisation landlords, no incomplete registrations and successful migration history',
  );
  log('QA reset verified: all 26 expected properties and required links, both organisation landlords, no performance data.');
}

export async function exportSavedRegistrationFixtures(outputPath, {
  aws = awsCommand, env = process.env, executeCommand = run, save = writeFile, log = console.log,
} = {}) {
  requireCondition(typeof outputPath === 'string' && outputPath.trim(), 'An output path is required for saved-registration fixtures');
  const {environment, spikeMode, longProfile} = fixtureQueryEnvironment(env);
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const sql = await readFile(new URL('../../src/main/resources/data-nft-saved-registration-fixtures.sql', import.meta.url), 'utf8');
  const fixtures = JSON.parse(await runPsql(environment, sql, executeCommand));
  const requiredCount = spikeMode ? (longProfile ? 470 : 230) : undefined;
  requireCondition(Array.isArray(fixtures) && (spikeMode
    ? fixtures.length === requiredCount
    : fixtures.length >= 92 && fixtures.length <= 101),
  spikeMode
    ? `Spike saved-registration fixtures need exactly ${requiredCount} distinct owners`
    : 'Saved-registration fixtures need 92 to 101 distinct owners for correctness and mixed load');
  requireCondition(fixtures.every(row =>
    ['subject', 'resumeJourneyId', 'deleteJourneyId', 'address'].every(field =>
      typeof row?.[field] === 'string' && row[field].trim())),
  'Saved-registration fixtures have missing fields');
  const ids = fixtures.flatMap(row => [row.resumeJourneyId, row.deleteJourneyId]);
  requireCondition(new Set(fixtures.map(row => row.subject)).size === fixtures.length &&
    new Set(ids).size === ids.length && ids.every(id => /^[A-Za-z0-9-]+$/.test(id)),
  'Saved-registration fixtures contain shared owners, reused states or unsafe IDs');
  await save(outputPath, `${JSON.stringify(fixtures)}\n`, {mode: 0o600});
  log(`Exported ${fixtures.length} distinct saved-registration owners; database unchanged.`);
  return fixtures;
}

export async function exportCompletedPropertyFixtures(outputPath, {
  aws = awsCommand, env = process.env, executeCommand = run, save = writeFile, log = console.log,
} = {}) {
  requireCondition(typeof outputPath === 'string' && outputPath.trim(), 'An output path is required for completed-property fixtures');
  const {environment, spikeMode, longProfile} = fixtureQueryEnvironment(env);
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const sql = await readFile(new URL('../../src/main/resources/data-nft-completed-property-fixtures.sql', import.meta.url), 'utf8');
  const fixtures = JSON.parse(await runPsql(environment, sql, executeCommand));
  const requiredCount = spikeMode ? (longProfile ? 582 : 282) : undefined;
  requireCondition(Array.isArray(fixtures) && (spikeMode
    ? fixtures.length === requiredCount
    : fixtures.length >= 109 && fixtures.length <= 121),
  spikeMode
    ? `Spike completed-property fixtures need exactly ${requiredCount} distinct owners`
    : 'Completed-property fixtures need 109 to 121 distinct owners for correctness and mixed load');
  requireCondition(fixtures.every(row =>
    typeof row?.subject === 'string' && row.subject.trim() &&
    typeof row?.address === 'string' && row.address.trim() &&
    Number.isSafeInteger(row?.propertyOwnershipId) && row.propertyOwnershipId > 0),
  'Completed-property fixtures have missing fields or unsafe IDs');
  requireCondition(new Set(fixtures.map(row => row.subject)).size === fixtures.length &&
    new Set(fixtures.map(row => row.propertyOwnershipId)).size === fixtures.length,
  'Completed-property fixtures contain shared owners or reused properties');
  requireOwnedCertificateFiles(fixtures);
  await save(outputPath, `${JSON.stringify(fixtures)}\n`, {mode: 0o600});
  log(`Exported ${fixtures.length} distinct completed-property owners; database unchanged.`);
  return fixtures;
}

function requireOwnedCertificateFiles(fixtures) {
  const keys = new Set();
  let sharedKey;
  let sharedVersionId;
  requireCondition(fixtures.every(row => Array.isArray(row.files) && row.files.length <= 20 &&
    row.files.every(file => {
      if (isSharedSeedCertificateKey(file?.objectKey)) {
        if (file.extension !== 'png' || typeof file.versionId !== 'string' || !file.versionId.trim() ||
            (sharedKey !== undefined && (sharedKey !== file.objectKey || sharedVersionId !== file.versionId))) return false;
        sharedKey = file.objectKey;
        sharedVersionId = file.versionId;
        return true;
      }
      const match = typeof file?.objectKey === 'string' &&
        /^certificateUpload\.seed-([0-9]+)\.[a-z-]+\.member-[0-9]+$/.exec(file.objectKey);
      if (!match || match[1] !== String(row.propertyOwnershipId) ||
          !['png', 'pdf'].includes(file?.extension) || keys.has(file.objectKey)) return false;
      keys.add(file.objectKey);
      return true;
    })), 'Certificate objects must be exclusive synthetic files owned by the exported property');
}

export async function exportJourneyFixtures(family, outputPath, {
  aws = awsCommand, env = process.env, executeCommand = run, save = writeFile, log = console.log,
} = {}) {
  const schemas = {
    'paid-registration': {
      strings: ['subject', 'address', 'postcode', 'building'],
      integers: ['localCouncilId', 'uprn'],
      unique: ['subject', 'uprn'],
      minimum: 456,
      maximum: 456,
      spikeLimit: 1353,
      longLimit: 2913,
    },
    'council-read': {
      strings: ['subject', 'actorName', 'councilName', 'targetName', 'targetEmail', 'targetSubject', 'address', 'uprn', 'landlordName'],
      integers: ['councilId', 'targetId', 'propertyId', 'propertyRegistrationNumber', 'landlordId', 'landlordRegistrationNumber'],
      unique: ['subject', 'councilId', 'targetId', 'propertyId'],
      minimum: 18,
      spikeLimit: 53,
      longLimit: 113,
    },
    operator: {
      strings: ['subject', 'councilName', 'targetName', 'targetEmail', 'targetSubject'],
      integers: ['councilId', 'targetId'],
      unique: ['subject', 'targetId'],
      minimum: 28,
      spikeLimit: 63,
      longLimit: 123,
    },
    agent: {
      strings: ['ownerSubject', 'address'],
      integers: ['propertyOwnershipId'],
      unique: ['ownerSubject', 'propertyOwnershipId'],
      minimum: 28,
      spikeLimit: 80,
      longLimit: 140,
      sqlFile: 'data-nft-agent-fixtures.sql',
    },
    joint: {
      strings: ['ownerSubject', 'address', 'inviteeSubject', 'invitedEmail'],
      integers: ['propertyOwnershipId'],
      unique: ['ownerSubject', 'propertyOwnershipId', 'inviteeSubject', 'invitedEmail'],
      minimum: 28,
      spikeLimit: 80,
      longLimit: 140,
      sqlFile: 'data-nft-joint-invite-fixtures.sql',
    },
    'joint-accept': {
      strings: ['ownerSubject', 'address', 'token', 'inviteeSubject', 'invitedEmail'],
      integers: ['propertyOwnershipId', 'invitationId'],
      unique: ['ownerSubject', 'propertyOwnershipId', 'token', 'invitationId', 'inviteeSubject', 'invitedEmail'],
      minimum: 28,
      spikeLimit: 80,
      longLimit: 140,
      sqlFile: 'data-nft-joint-accept-fixtures.sql',
    },
    'agent-access': {
      strings: ['ownerSubject', 'address', 'token', 'invitedEmail'],
      integers: ['propertyOwnershipId'],
      unique: ['ownerSubject', 'propertyOwnershipId', 'token', 'invitedEmail'],
      minimum: 28,
      spikeLimit: 80,
      longLimit: 140,
      sqlFile: 'data-nft-agent-access-fixtures.sql',
    },
    'organisation-team-ramp-preparation': {
      strings: ['subject', 'name'],
      integers: ['organisationId', 'registrationNumber'],
      unique: ['subject', 'organisationId', 'registrationNumber'],
      minimum: 17,
      spikeLimit: 52,
      longLimit: 112,
      sqlFile: 'data-nft-organisation-team-ramp-fixtures.sql',
    },
    'organisation-team-ramp': {
      strings: ['subject', 'name', 'invitationToken', 'invitedEmail'],
      integers: ['organisationId', 'registrationNumber'],
      unique: ['subject', 'organisationId', 'registrationNumber', 'invitationToken', 'invitedEmail'],
      minimum: 17,
      spikeLimit: 52,
      longLimit: 112,
      sqlFile: 'data-nft-organisation-team-ramp-fixtures.sql',
    },
    'organisation-team-preparation': {
      strings: ['subject', 'name'],
      integers: ['organisationId', 'registrationNumber'],
      unique: ['subject', 'organisationId', 'registrationNumber'],
      minimum: 17,
      spikeLimit: 17,
      sqlFile: 'data-nft-organisation-team-fixtures.sql',
    },
    'organisation-team': {
      strings: ['subject', 'name', 'invitationToken', 'invitedEmail'],
      integers: ['organisationId', 'registrationNumber'],
      unique: ['subject', 'organisationId', 'registrationNumber', 'invitationToken'],
      minimum: 17,
      spikeLimit: 17,
      sqlFile: 'data-nft-organisation-team-fixtures.sql',
    },
    offboarding: {
      strings: ['action', 'subject', 'address'],
      integers: ['propertyOwnershipId'],
      unique: ['subject', 'propertyOwnershipId'],
      minimum: 28,
      spikeLimit: 80,
      longLimit: 140,
      sqlFile: 'data-nft-joint-offboarding-deregister-property-fixtures.sql',
      action: 'deregister-property',
    },
  };
  const schema = Object.hasOwn(schemas, family) && schemas[family];
  requireCondition(schema, 'Unsupported journey fixtures family');
  requireCondition(typeof outputPath === 'string' && outputPath.trim(), 'An output path is required for journey fixtures');
  const {environment, spikeMode, longProfile} = fixtureQueryEnvironment(env);
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const sql = await readFile(
    new URL(`../../src/main/resources/${schema.sqlFile ?? `data-nft-${family}-fixtures.sql`}`, import.meta.url),
    'utf8',
  );
  const fixtures = JSON.parse(await runPsql(environment, sql, executeCommand));
  const minimum = spikeMode ? (longProfile ? schema.longLimit ?? schema.spikeLimit : schema.spikeLimit) ?? schema.minimum : schema.minimum;
  const maximum = spikeMode ? minimum : schema.maximum ?? 101;
  requireCondition(Array.isArray(fixtures) && fixtures.length >= minimum && fixtures.length <= maximum,
    `Journey fixtures need ${minimum} to ${maximum} distinct actors`);
  requireCondition(fixtures.every(row =>
    schema.strings.every(field => typeof row?.[field] === 'string' && row[field].trim()) &&
    schema.integers.every(field => Number.isSafeInteger(row?.[field]) && row[field] > 0)),
  'Journey fixtures have missing fields or unsafe IDs');
  requireCondition(schema.unique.every(field => new Set(fixtures.map(row => row[field])).size === fixtures.length),
    'Journey fixtures contain shared actors or records');
  if (schema.action) {
    requireCondition(fixtures.every(row => row.action === schema.action),
      `Offboarding fixtures must all select ${schema.action}`);
  }
  if (family === 'joint' || family === 'joint-accept') {
    const owners = new Set(fixtures.map(row => row.ownerSubject));
    requireCondition(fixtures.every(row => !owners.has(row.inviteeSubject)),
      'Joint invitation owners and invitees must be disjoint');
  }
  if (['agent', 'joint', 'joint-accept', 'agent-access', 'offboarding'].includes(family)) {
    requireOwnedCertificateFiles(fixtures);
  }
  if (family === 'joint-accept' || family === 'agent-access' || family === 'organisation-team' || family === 'organisation-team-ramp') {
    requireCondition(fixtures.every(row => /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
      .test(row.token ?? row.invitationToken)),
      'Prepared invitation tokens must be UUIDs');
    if (family === 'agent-access') {
      requireCondition(fixtures.every(row => row.hasPassword === false), 'Agent access requires fresh password setup');
    }
  }
  if (family === 'organisation-team-ramp-preparation' || family === 'organisation-team-preparation') {
    requireCondition(fixtures.every(row => !row.invitationToken && !row.invitedEmail),
      'Organisation preparation requires uninvited actors');
  }
  if (family === 'paid-registration') {
    const addresses = fixtures.map(row => row.address.trim().replace(/\s+/g, ' ').toLowerCase());
    requireCondition(new Set(addresses).size === fixtures.length, 'Paid registration fixtures must have exclusive addresses');
  }
  if (family === 'council-read') {
    requireCondition(fixtures.every(row => typeof row.targetManager === 'boolean' &&
      (row.licenseType == null || Number.isSafeInteger(row.licenseType) && row.licenseType >= 0)),
    'Council read fixtures have invalid user or licensing fields');
  }
  if (family === 'operator' || family === 'council-read') {
    const subjects = new Set(fixtures.map(row => row.subject));
    requireCondition(fixtures.every(row => typeof row.targetManager === 'boolean' && !subjects.has(row.targetSubject)),
      'Journey fixtures contain unsafe removal targets');
  }
  await save(outputPath, `${JSON.stringify(fixtures)}\n`, {mode: 0o600});
  log(`Exported ${fixtures.length} distinct ${family} actors; database unchanged.`);
  return fixtures;
}

export async function exportOrganisationFixtures(outputPath, {
  aws = awsCommand, env = process.env, executeCommand = run, save = writeFile, log = console.log,
} = {}) {
  requireCondition(typeof outputPath === 'string' && outputPath.trim(), 'An output path is required for organisation fixtures');
  const {environment, spikeMode, longProfile} = fixtureQueryEnvironment(env);
  requireCondition((await aws('sts', 'get-caller-identity')).Account === account, 'Wrong NFT AWS account');
  const sql = await readFile(new URL('../../src/main/resources/data-nft-organisation-fixtures.sql', import.meta.url), 'utf8');
  const fixtures = JSON.parse(await runPsql(environment, sql, executeCommand));
  const requiredCount = spikeMode ? (longProfile ? 470 : 230) : undefined;
  requireCondition(Array.isArray(fixtures) && (spikeMode
    ? fixtures.length === requiredCount
    : fixtures.length >= 92 && fixtures.length <= 101),
  spikeMode
    ? `Spike organisation fixtures need exactly ${requiredCount} distinct administrators`
    : 'Organisation fixtures need 92 to 101 distinct administrators for correctness and mixed load');
  requireCondition(fixtures.every(row =>
    typeof row?.subject === 'string' && row.subject.trim() &&
    typeof row?.name === 'string' && row.name.trim() &&
    Number.isSafeInteger(row?.organisationId) && row.organisationId > 0 &&
    Number.isSafeInteger(row?.registrationNumber) && row.registrationNumber > 0),
  'Organisation fixtures have missing fields or unsafe IDs');
  requireCondition(['subject', 'organisationId', 'registrationNumber'].every(field =>
    new Set(fixtures.map(row => row[field])).size === fixtures.length),
  'Organisation fixtures contain shared administrators, organisations or registration numbers');
  await save(outputPath, `${JSON.stringify(fixtures)}\n`, {mode: 0o600});
  log(`Exported ${fixtures.length} distinct organisation administrators; database unchanged.`);
  return fixtures;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  try {
    if (process.argv[2] === '--verify-only') await migrateAndVerifySeededDataset({
      afterMigrate: async () => {
        const path = process.env.NFT_SEED_MIGRATION_RECEIPT;
        if (!path) return;
        requireCondition(process.env.NFT_DB_RUN_OWNED === 'true' &&
          /^[a-f0-9]{40}$/.test(process.env.GITHUB_SHA ?? ''), 'Invalid NFT migration checkpoint identity');
        const owner = runApplicationName(process.env);
        await writeFile(path, `${owner}:${process.env.GITHUB_SHA}\n`, {mode: 0o600, flag: 'wx'});
      },
    });
    else if (process.argv[2] === '--cleanup-owned') await cleanupOwnedDatabaseSessions();
    else if (process.argv[2] === '--verify-initialized') await verifyInitializedDataset();
    else if (process.argv[2] === '--verify-qa') await verifyQaFixtures();
    else if (process.argv[2] === '--export-saved-fixtures') await exportSavedRegistrationFixtures(process.argv[3]);
    else if (process.argv[2] === '--export-property-fixtures') await exportCompletedPropertyFixtures(process.argv[3]);
    else if (process.argv[2] === '--export-organisation-fixtures') await exportOrganisationFixtures(process.argv[3]);
    else if (process.argv[2] === '--export-journey-fixtures') await exportJourneyFixtures(process.argv[3], process.argv[4]);
    else if (process.argv[2]) throw new Error('Unsupported NFT database operation');
    else await loadSeededDataset({
      target: process.env.DEPLOYMENT_ENVIRONMENT,
      account: process.env.AWS_ACCOUNT_ID,
      bucket: process.env.NFT_SEED_DUMP_BUCKET,
      key: process.env.NFT_SEED_DUMP_KEY,
    });
    console.log('NFT database operation completed and verified.');
  } catch (error) {
    console.log(`NFT seed dump load details: ${error.message}`);
    console.error('NFT seed dump load failed.');
    process.exitCode = 1;
  }
}
