# Performance tests

The NFT workflow runs basic landlord journeys, saved-registration resume/deletion, completed-property
and organisation updates, gas/electrical certificates, organisation registration/team operations,
joint invitations/acceptance, agent access/property updates, operator operations and property
deregistration, plus paid property registration and basic council reads. Twelve families run
concurrently; preparation and sequential checks also exercise the restored journeys. Landlord
registration is a proxy; the paid-registration family exercises a single synthetic variant.

## Merge and release order

The changes are split for focused review: seeder/data generation (#2259), Gatling journeys/assertions
(#2260), fixtures/workflow/recovery (#2261), and infrastructure (communitiesuk/prsdb-infra#395).
Merge #2259, then #2260, then #2261; update/retarget each child onto main and rerun checks after its
parent merges. Infra can merge independently, but the approved NFT task-definition-state plan,
apply/configuration of the managed worker revision and webapp release are required before execution.
Merging alone does not deploy or establish load acceptance.

## Prerequisites

Use the seeder and supported Gatling changes together with this orchestration. The NFT environment needs
the seeded database dump, its pinned S3 version and checksum, an exact active VPC restore task revision,
the restore worker's S3/KMS access and the workflow runner's ECS, SSM and restore permissions.
The runner also needs `ecs:DescribeServices` and `ecs:UpdateService` on the NFT async-worker
service, plus the scoped task-list and task-describe permissions used to verify its shutdown.
By default, the workflow discovers the highest-numbered active managed restore task revision.
The optional `restore-task-definition` input selects an exact revision instead. The workflow does not
use the `NFT_RESTORE_TASK_DEFINITION` environment variable. The restore worker task definition must
contain the pinned dump inputs and verification settings.
Certificate metadata in a database dump does not contain file bodies: the matching synthetic objects
must be available in the app's storage for property and certificate checks.

For local development use Docker, Node 22+, the JDK required by the build and the normal `.env`.
Start the local dependencies and the official One Login simulator:

```bash
docker compose -f docker-compose.local.yml up -d --wait
docker run --rm --name prsdb-performance-simulator \
  -p 127.0.0.1:13000:3000 -e INTERACTIVE_MODE=true \
  ghcr.io/govuk-one-login/simulator@sha256:0d5e62c1db1c400c4881be2270b3f08aeb55c72ca3d9eb9a6e5196becef6f5e5
```

In another terminal start the local app and simulator bootstrap:

```bash
node --env-file=.env scripts/performance-tests/start-local.mjs
```

The bootstrap uses `SERVER_PORT` and `ONE_LOGIN_SIMULATOR_PORT` if set, and creates disposable signing
keys. It does not reset the database. Only on a disposable local database, stop the app and use
`FLYWAY_CLEAN_DISABLED=false ./gradlew flywayClean --console=plain` before starting it if a fresh schema
is needed. The bootstrap loads the local performance address fixture.

For local paid-registration variants, start the bootstrap with
`node --env-file=.env scripts/performance-tests/start-local.mjs --performance-dependencies` instead.
This adds the `performance-test` profile and uses loopback synthetic payment and EPC services; it
does not need staging EPC credentials. The ordinary bootstrap keeps its existing profiles.

The paid fixture SQL skips the first 3,000 landlords, so use a disposable locally seeded database
with enough eligible landlords; the small default local seed is insufficient. With `PGHOST`,
`PGPORT`, `PGDATABASE`, `PGUSER` and authentication already configured for that database, export
the fixtures read-only and create the synthetic PDF outside the checkout:

```bash
mkdir -p "$HOME/prsdb-performance-local"
PGOPTIONS="-c default_transaction_read_only=on" psql -X -qAt \
  -f src/main/resources/data-nft-paid-registration-fixtures.sql \
  -o "$HOME/prsdb-performance-local/paid-fixtures.json"
node scripts/performance-tests/local-registration-certificate.mjs "$HOME/prsdb-performance-local/certificate.pdf"
```

Run one warm-up and one measured vacant registration with distinct exported subjects:

```bash
./gradlew gatlingRun --non-interactive \
  --simulation uk.gov.communities.prsdb.webapp.performance.RegistrationSimulation \
  -Dgatling.target=local -Dgatling.basic.mode=baseline -Dgatling.basic.iterations=1 \
  -Dgatling.baseUrl=http://localhost:8080 \
  -Dgatling.simulatorUrl=http://127.0.0.1:13000 \
  -Dgatling.basic.landlordSubject=urn:fdc:gov.uk:2022:UVWXY \
  -Dgatling.registration.variants=VACANT_MANUAL_EXEMPT \
  -Dgatling.registration.fixturePath="$HOME/prsdb-performance-local/paid-fixtures.json" \
  -Dgatling.registration.certificatePath="$HOME/prsdb-performance-local/certificate.pdf"
```

Each selected variant needs one distinct fixture per warm-up and measured iteration. Re-export
from an appropriate fresh disposable seed before repeating a run. Upload variants require the PDF;
it is synthetic and not valid for real compliance use.

Run the basic journeys with a fresh registration subject prefix for each run:

```bash
./gradlew gatlingRun --non-interactive \
  --simulation uk.gov.communities.prsdb.webapp.performance.BasicJourneysSimulation \
  -Dgatling.target=local -Dgatling.basic.mode=baseline \
  -Dgatling.baseUrl=http://localhost:8080 \
  -Dgatling.simulatorUrl=http://127.0.0.1:13000 \
  -Dgatling.basic.landlordSubject=urn:fdc:gov.uk:2022:UVWXY \
  -Dgatling.basic.registrationSubject=urn:fdc:gov.uk:2026:PERF-REGISTRATION-001
```

For an NFT-equivalent local check, explicitly align the local feature flags with the intended NFT
configuration. In particular, the local profile enables active/inactive and international addresses,
which can change the pages used by these journeys. The profile-update fixture must be an unverified
landlord with an active registered property whose list address matches its detail address apart from
an optional `England` suffix. The default
`UVWXY` local fixture does not necessarily meet these requirements; use a disposable, appropriately
prepared dataset rather than changing a shared development database.

The completed-property ownership update exercises the `ASSOCIATED_PARTIES` journey, retaining
existing freeholders and superior landlords while selecting leasehold. The current offboarding
journey uses the legacy deregistration route and requires `ACTIVE_INACTIVE` to be disabled.
Confirm the NFT flags before running; these paths do not cover the alternative flag states.

For locally restored seeded property fixtures, export the matching SQL through a read-only database
connection, then prepare synthetic file bodies in an existing isolated storage root outside the
repository and its ancestors:

```bash
node scripts/performance-tests/local-seed-files.mjs property-fixtures.json /absolute/path/isolated-storage-root
node scripts/performance-tests/local-registration-certificate.mjs synthetic-certificate.pdf
```

Use the isolated directory as the app working directory, with an absolute jar path and a `src` link
to the checkout. The fixture helper refuses unsafe paths, symlinks, conflicting objects and non-seed
keys. The generated certificate is synthetic and not valid for any real compliance purpose.

## NFT workflow and recovery

When a new baseline is needed (for example, no suitable baseline for an initial run, changed fixtures
or certificate handling, or schema changes incompatible with the existing baseline), deploy compatible
app/seeder/dump and NFT infrastructure prerequisites, then run
[**Generate NFT seed dump**](https://github.com/communitiesuk/prsdb-infra/actions/workflows/generate-nft-seed.yml)
from infra `main`. Verify and select the matching manifest-bound restore baseline before running
performance tests; the Action does not switch it automatically. A suitable existing baseline can be
reused with compatible migrations, so not every first run or schema change requires regeneration.
Preserve the old usable baseline until the replacement is verified.

Dispatch **Run Performance Tests** from `nft`. It checks for changes, compiles Gatling, stops actual
writers, restores the pinned dump in the VPC, migrates and verifies it, starts the app and prepares
the simulator. It exports bounded, distinct saved-registration owners, sole-property owners and
organisation administrators through a read-only tunnel. It prepares invitations through the application
and re-exports matching tokens before their consumers run. Basic/property/profile/certificate checks
precede the ramp; additional restored sequential checks follow it. The ramp uses exclusive actors,
properties and organisations, two-second pauses, a five-minute ramp and a fifteen-minute hold.
It requires zero request failures and exact journey completions. Insufficient or overlapping fixture
pools fail closed; randomized seed eligibility is not assumed to guarantee capacity.

The workflow records ownership and recovery metadata for the exact run, workers, services
and simulator state. It records the async service's original task definition and desired count before
stopping it, tracks tasks active at writer shutdown, and keeps it stopped through the QA reset.
Each tracked task must be observed STOPPED once; its proof is checkpointed so an expired historical
ECS task record cannot block the later restore preflight. Missing records for unproven tasks fail
closed. Fresh active-task listings, service counts and scheduled-writer checks must still show no writers.
Cleanup independently attempts worker and readiness recovery, stops actual
writers before the QA reset and fails closed if required recovery state is missing. After successful
Flyway migration and validation it analyzes the seed before checking the dataset. If seed verification
fails after migration, recovery can reset QA only when the same-run migration receipt, writer shutdown
and database-session cleanup all succeed. Cleanup terminates only this run's named database sessions
and refuses to reset while any other client remains; its checks are not a lock against new clients.
The workflow resets QA without updating ECS to the latest task revisions, verifies the unchanged RDS
class (or restores its original class when resizing is enabled), restarts the recorded app revision
and verifies the required QA properties and links. If app
startup or QA verification fails, it attempts to stop the app again; a failure to stop it requires
operator intervention. A separate recovery job restores
the recorded async revision and desired count only after the reset, app recovery and QA verification
succeed. If they fail or ownership state is unavailable, the async worker remains stopped for manual
reconciliation to avoid writing to a potentially incomplete database. Preserve private recovery
checkpoints and investigate a failed or missing-state cleanup before retrying; do not fabricate state. The manual
**Reset Database - NFT** workflow can instead verify the existing QA baseline with `verify-only`.
Unverified restoration of modified environment settings requires operator intervention.

Before changing the environment, the workflow checks for active NFT infrastructure
apply and deploy workflows. The checks are not atomic, so simultaneous starts can
still overlap. Local Terraform applies and direct AWS changes are not covered;
coordinate them with the test and deployment owners. The temporary `resize-database` dispatch input
defaults to `false` and must remain disabled until after go-live: database sizing is managed manually.
The run records the live instance class, skips both resize steps, and verifies the class is unchanged
with no pending modifications after the QA reset, before restarting services. Existing RDS health
and storage preflight checks still apply.
When explicitly enabled, after stopping writers the workflow
checks for pending RDS modifications and changes `nft-database` from
`db.t4g.small` to `db.m8g.2xlarge`. It checkpoints the original class and resize
intent before modifying RDS. After the QA reset it returns the database to the
original class before starting the app or async worker.

The workflow records RDS storage optimisation status immediately before and after the
Gatling workload in the run summary. These observations are advisory: unavailable or
unexpected status is reported as unknown and does not stop the tests. Optimisation
may start and finish between the snapshots, so "not observed at boundary" does not
prove that it did not overlap the run. NFT uses the production-sized DB class during
the workload, but its data and storage history can differ from production.

An interrupted run or unverified recovery requires an operator. Workflow checks
do not block a new operation after a failed run ends. Inspect the run's private recovery checkpoint, the current RDS
class, status and pending modifications, and the original writer and maintenance
schedule states. Resume only a verified recovery belonging to that run; do not
repeat a resize whose result is unknown or start another operation while a resize or
Terraform apply is in flight. If migration proof, writer shutdown or session cleanup is missing,
keep writers stopped and complete the database and service recovery manually.
Never remove a Terraform state lock as part of performance-test recovery.

For an explicitly approved recovery exercise, the `fail-seed-verification` dispatch input forces a run
and deliberately fails after migration, ANALYZE and all seed checks succeed. It does not weaken the
checks or run Gatling, and it does not simulate an orphaned database backend. Verify the QA reset,
recorded service revisions, scaling and schedules after the exercise before another run.

Recovery checkpoints are stored in the private NFT seed bucket under
`performance-recovery/<run-id>/<attempt>/` for seven days, not in GitHub artifacts. Gatling stdout,
stderr and the report archive are also uploaded privately. Public output contains only bounded
progress and workflow summaries; the workflow summary provides the authorised operator's command to
download the private report. Do not attach checkpoints, raw logs or reports to public issues, pull
requests or artifacts. Raw Gatling logs are captured in mode-0600 runner-temporary files; private
upload failure fails the job.

### Notification isolation and scan-result worker gate

The workflow records the original async task revision and desired count, including zero, and requires
an active baseline revision. It stops actual worker tasks during database replacement. A nonempty or
unverified scan-result queue blocks replacement. The harness scripts never purge, receive, redrive or
delete messages and do not request email queue or email dead-letter queue attributes.

Before correctness and load stages, `start-async` clones the original worker task, retaining its roles
and NFT destinations, restores the pre-simulator worker profiles
`web-server-deactivated,scan-result-worker,nft`, and pins the running candidate app's image digest.
The worker has neither `one-login-simulator` nor `email-worker`: it processes scan results but does
not consume queued email. Any worker notification delivery uses Notify with the inherited TEST API
key, not notification stubs; queued emails wait for the original email worker to restart after recovery.
The temporary app keeps `one-login-simulator,performance-test` and its primary email, SMS and letter
stubs. No One Login configuration or OAuth auto-configuration is changed.
Both clones inherit the existing `EMAILNOTIFICATIONS_APIKEY` secret reference and other Notify
configuration unchanged; no dummy key, key value or new secret name is inserted.
The app alone may retain exactly `JAVA_TOOL_OPTIONS=-Dio.netty.allocator.type=pooled` from its baseline.
Other JVM-option values, secret-backed JVM options and all worker JVM-option overrides remain rejected.

**The NFT Notify secret must contain a Notify TEST API key, including after recovery.** This is the
primary protection against real delivery for worker notification calls and queued mail handled by
the original worker, and a backstop for the app's stubs. The harness does not read the key value or
verify its type. Confirming the secret contains a TEST key is an operational prerequisite.
Never substitute a live or team key
while performance messages could remain.

Every Gatling stage freshly verifies the owned app and worker task definitions, app stub and scan-only
worker profiles, notification configuration, actual task digests and absence of container command/
environment overrides. It also checks that no original-family worker is running or pending, all nine maintenance
schedules remain disabled, and no scheduled writers are active. Profile/digest checks alone do not
prove listener startup or scanning: an approved startup/upload canary remains necessary.

Candidate ownership and partial failures are retained in the private worker checkpoint. Cleanup drains
scan work and stops candidate tasks before restoring app configuration, restores the baseline worker
revision at zero, and retires only an unreferenced run-owned candidate. Ambiguous ownership, unexpected
service references or draining tasks block reset.
Only after reset and application QA verification can the exact original worker revision/count restart;
the nine maintenance schedules are restored after verified worker recovery. There is deliberately no
email queue/DLQ drain barrier or additional email-queue IAM requirement. This route does not prove those
queues are empty, and recovery may leave queued messages for the baseline worker using the TEST key.
There is no automatic purge or redrive.
The normal compatibility path requires the workflow/reset SHA to match the deployed app image and
checks the app and worker images. An explicit differing `expected-app-sha` requires the compatibility
task-definition variable (or legacy secret) and app-SHA variable; missing or mismatched evidence
fails closed. Never restart an old image against an unverified schema.

Before schedules or writers change, the workflow discovers or validates and checkpoints the exact active
managed restore task revision and immutable dump identity. Its environment must declare `NFT_DUMP_VERSION`,
`NFT_DUMP_BYTES` and `NFT_DUMP_SHA256` independently of `NFT_CERTIFICATE_KEY`,
`NFT_CERTIFICATE_VERSION`, `NFT_CERTIFICATE_DUMP_VERSION`, `NFT_CERTIFICATE_DUMP_BYTES` and
`NFT_CERTIFICATE_DUMP_SHA256`. The three certificate-bound dump fields must exactly match the restore
dump fields. The certificate key must be `seeding/certificate_template.png` or
`seeding/certificate-references/<positive-run-id>-<positive-attempt>.png`. The workflow checks the
exact certificate version in `prsdb-uploaded-files-nft` before schedule changes and again before
launch; unavailable or mismatched identities stop the run before schedules or writers are changed.
This preflight also gates the first live run when the selected revision uses the legacy shared
certificate key: the exact pinned version must still exist and its published dump binding must match.
There is no fallback to another certificate version. If the check fails, an authorised operator must
publish a matching seed manifest and update the managed restore revision before retrying. Local tests
exercise the fail-closed check but cannot verify the currently deployed AWS task definition or object.

The seed generator copies the versioned template to a run-owned key and publishes a private,
versioned manifest binding that copy to the exact dump upload. Deploy an application version that
accepts the per-run key before deploying or running the new seed task. For a new baseline, an
authorised operator must retrieve the exact manifest version recorded in that seed task's private
dump log, use its dump and certificate fields together to update the managed restore task and its
scoped policy, and deploy those changes separately. Do not select the latest dump or manifest by key.
The existing baseline uses a historically verified legacy certificate identity; local tests do not
establish that version's current availability.

The 700-day retention period starts when a certificate version becomes noncurrent, not when its dump
is restored. If the pinned version has expired or is inaccessible, publish a regenerated seed with
matching metadata; do not substitute the latest object. The
NFT-only orchestrator policy extension requires separate approval and application; local mocks do not
prove live queue, listener or access readiness.
An approved operator must check the exclusive test window, absence of incoming or unowned work, and
queue/DLQ health before a live run.

### Retry or inspect recovery

Rerun a failed recovery job in the same workflow run, or use `gh run rerun <run-id> --failed`.
The recovery selector retrieves that run's checkpoints and chooses the latest valid attempt. Do not
retry the workload or dataset restore in the same run: start a fresh run for those.

For private inspection, use an already-approved NFT operator profile with access to the recovery
prefix and its KMS key. Substitute the run and attempt values from GitHub Actions:

```sh
export AWS_PROFILE='<approved NFT profile>'
export AWS_REGION=eu-west-2
export GITHUB_RUN_ID=123456
export GITHUB_RUN_ATTEMPT=2
export RUNNER_TEMP="$HOME/.cache/prsdb-nft-recovery-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"
mkdir -p -m 700 "$RUNNER_TEMP"
node scripts/performance-tests/nft-recovery-state.mjs download
node scripts/performance-tests/nft-recovery-state.mjs select
```

The selected state remains under `RUNNER_TEMP`. The workflow role is GitHub-OIDC-only; it does not
grant direct operator-profile access.

Large datasets can require additional app startup time; ensure the environment's startup readiness
configuration is appropriate before an approved run. Run
`./gradlew performanceTest --console=plain` for the Gatling contracts.

Registration confirmation headings and payment-summary labels are resolved through the app's
`YamlMessageSource` from the checked-out message bundle, as is the joint-invitation rejection heading.
The HTTP contract fixtures use those real messages rather than copied UI wording. Quote and confirmation
labels may differ; the harness still requires unique, non-empty amount and date values and compares
them across both pages. For a workflow-only revision using `expected-app-sha`, check that its message
bundle matches the deployed app as well as checking migration compatibility.

## Limitations and evidence

The concurrent mix retains the landlord-registration proxy at 26/minute and saved, completed-property
and organisation-profile updates at 4/minute each. Six additional families run at provisional 1/minute:
gas/electrical compliance, organisation registration/team, joint acceptance, agent access/update,
operator and deregistration. Organisation registration/team share one arrival. Paid vacant/manual/exempt
property registration adds 26/minute and basic council reads add 1/minute. This is 71 arrivals/minute
at hold and 1,239 measured starts over the five-minute ramp and fifteen-minute hold: 767 in the original
ten families, 455 paid registrations and 17 council reads. One paid and one council warm-up precede
the measured ramp. The added rates are assumptions, not measured production traffic; the landlord
proxy alone does not establish paid-registration capacity.

Previously successful **local real-application Gatling runs** recorded:

| Journey | Successful requests |
|---|---:|
| Organisation registration / team invitation / acceptance / access change | 572 / 187 / 253 / 99 |
| Joint invitation operations / acceptance | 264 / 156 |
| Agent preparation / access and updates | 360 / 264 |
| Operator operations | 300 |
| Property deregistration | 156 |

These are historical sequential results, not expanded concurrent or NFT acceptance. Fresh fixture/HTTP
contracts validate restored code; a subsequent approved NFT run must validate the combined workload.
Joint rejection and existing-password agent variants are not claimed: preserved simulations support
acceptance and unclaimed invitations. Exhaustive paid-registration and council variants, the failing
public EPC readiness path and EPC-dependent scenarios remain excluded. Gas/electrical checks remain included.

NFT run 43063425738 passed its then-supported correctness checks and QA recovery, but two of 31,257
ramp requests failed at simulator OAuth authorization because WAF `SQLi_QUERYARGUMENTS` matched nonce/state.
It did not run the restored extended families. Earlier expanded NFT attempts stopped in preparation;
skipped journeys are not demonstrated failures. Public EPC readiness failure does not establish an
internal loopback EPC failure; the payment roundtrip in those earlier attempts was skipped rather than
proven failing.
No agreed latency SLO, successful combined NFT acceptance or paid-registration capacity is claimed.
