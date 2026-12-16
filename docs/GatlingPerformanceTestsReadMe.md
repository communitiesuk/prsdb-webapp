# Performance tests

The Gatling harness covers the main landlord, property, compliance, organisation, joint landlord,
agent, operator and council journeys. In NFT the journey families run concurrently against a restored
large dataset, with sequential correctness checks before and after the load ramp. Landlord
registration is a proxy, and paid registration exercises a single synthetic variant.

## Releasing changes

Infrastructure changes the harness depends on, such as the restore task definition and IAM
permissions in `prsdb-infra`, must be merged and applied to NFT before the matching webapp change is
released. Release webapp changes to NFT through the normal `main` to `nft` release. Merging does not
deploy anything or establish load acceptance.

After any NFT deployment or infrastructure apply, check that the active restore task definition still
pins the intended seed dump before dispatching a run.

## Running locally

You need Docker, Node 22+, the JDK required by the build and the normal `.env`. Start the local
dependencies and the One Login simulator. Use the simulator image digest pinned in `prsdb-infra`'s
**Mirror One Login Simulator image** workflow:

```bash
docker compose -f docker-compose.local.yml up -d --wait
docker run --rm --name prsdb-performance-simulator \
  -p 127.0.0.1:13000:3000 -e INTERACTIVE_MODE=true \
  ghcr.io/govuk-one-login/simulator@<pinned digest>
```

In another terminal, start the app and simulator bootstrap:

```bash
node --env-file=.env scripts/performance-tests/start-local.mjs
```

The bootstrap uses `SERVER_PORT` and `ONE_LOGIN_SIMULATOR_PORT` if set, creates disposable signing
keys and loads the local performance address fixture. It does not reset the database. If you need a
fresh schema on a disposable local database, stop the app and run
`FLYWAY_CLEAN_DISABLED=false ./gradlew flywayClean --console=plain`.

Align local feature flags with NFT before comparing results: the local profile enables some features,
such as active/inactive and international addresses, that change journey pages. Use a disposable
dataset rather than a shared development database.

Run the basic journeys with a fresh registration subject for each run:

```bash
./gradlew gatlingRun --non-interactive \
  --simulation uk.gov.communities.prsdb.webapp.performance.BasicJourneysSimulation \
  -Dgatling.target=local -Dgatling.basic.mode=baseline \
  -Dgatling.baseUrl=http://localhost:8080 \
  -Dgatling.simulatorUrl=http://127.0.0.1:13000 \
  -Dgatling.basic.landlordSubject=urn:fdc:gov.uk:2022:UVWXY \
  -Dgatling.basic.registrationSubject=urn:fdc:gov.uk:2026:PERF-REGISTRATION-001
```

### Paid registration

Start the bootstrap with `--performance-dependencies`. This adds the `performance-test` profile and
uses local synthetic payment and EPC services:

```bash
node --env-file=.env scripts/performance-tests/start-local.mjs --performance-dependencies
```

Paid registration needs a locally seeded database with enough eligible landlords; the default local
seed is too small. With the `PG*` connection variables set for that database, export the fixtures
read-only and create a synthetic certificate outside the checkout:

```bash
mkdir -p "$HOME/prsdb-performance-local"
PGOPTIONS="-c default_transaction_read_only=on" psql -X -qAt \
  -f src/main/resources/data-nft-paid-registration-fixtures.sql \
  -o "$HOME/prsdb-performance-local/paid-fixtures.json"
node scripts/performance-tests/local-registration-certificate.mjs "$HOME/prsdb-performance-local/certificate.pdf"
```

Then run a variant. Each warm-up and measured iteration needs its own fixture, so re-export from a
fresh seed before repeating:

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

### Seeded property fixtures

Seeded databases contain certificate metadata but not file bodies. Export the property fixtures
read-only, then create synthetic files in an isolated storage directory outside the repository:

```bash
node scripts/performance-tests/local-seed-files.mjs property-fixtures.json /absolute/path/isolated-storage-root
```

Run the app from that directory, using an absolute jar path and a `src` link to the checkout.
Generated certificates are synthetic and not valid for real compliance use.

### Contract tests

Run `./gradlew performanceTest --console=plain` to check the Gatling journeys against HTTP fixtures.
Some headings and labels are read from the app's message bundle, so the harness must run from the
same revision as the deployed app.

## Running in NFT

### Before a run

- Get approval for an exclusive test window, and check there is no other NFT deployment, Terraform
  apply or unowned work in progress. The workflow checks for active NFT deploy and apply workflows,
  but this is not atomic and does not cover local applies or manual AWS changes.
- Confirm the restore task definition pins the intended seed dump (version, size and SHA-256) and its
  matching certificate. Use the latest verified seed, not the latest object in the bucket.
- Confirm in GOV.UK Notify that the NFT key is a TEST key, so no emails are delivered. Secret names
  and feature flags are not enough evidence. Do not run if this cannot be confirmed.
- Check that queues and dead-letter queues are empty and the database has no pending modifications.

### Dispatch

Dispatch **Run Performance Tests** from the `nft` branch. The deployed app must match the workflow
revision; if `expected-app-sha` is set it must equal the workflow SHA.

| Input | Purpose |
|---|---|
| `force` | Run even if NFT has not changed since the last successful run |
| `resize-database` | Default `true`. Scale the database up for the run and restore its original class afterwards |
| `restore-task-definition` | Use an exact restore task revision instead of the latest active managed revision |
| `fail-smoke`, `fail-gatling`, `fail-seed-verification` | Deliberately fail at that stage, for approved recovery exercises only |

The workflow:

1. Stops scheduled tasks and writers, and scales the database up if requested.
2. Restores the pinned dump inside the VPC, then migrates and verifies it.
3. Starts the app, an isolated email and scan-result worker, and the One Login simulator.
4. Exports fixtures read-only and runs the sequential correctness checks.
5. Runs the concurrent ramp, then further sequential checks.
6. Resets the database to the QA baseline, restores its original class, then restarts the recorded app
   and worker revisions, schedules and autoscaling, and verifies the QA fixtures.

```mermaid
flowchart TD
    subgraph Prepare
        P1[Stop schedules and writers] --> P2["Scale database up (if requested)"]
        P2 --> P3[Restore pinned dump, migrate and verify]
        P3 --> P4[Start app, isolated worker and simulator]
    end
    subgraph Test
        T1[Export fixtures read-only] --> T2[Sequential correctness checks]
        T2 --> T3[Concurrent load ramp]
        T3 --> T4[Sequential correctness checks]
    end
    subgraph Recover["Recover (runs even if earlier steps fail)"]
        R0{State proven to<br/>belong to this run?}
        R0 -- Yes --> R1[Reset database to QA baseline]
        R1 --> R2["Restore original database class (if resized)"]
        R2 --> R3[Restart recorded app and worker,<br/>schedules and autoscaling]
        R3 --> R4[Verify QA fixtures]
        R0 -- No --> RX[Leave writers stopped<br/>for an operator]
    end
    P4 --> T1
    T4 --> R0
```

The load profile (arrival rates, ramp and hold durations) is defined in `BaselineLoadProfile.kt`.
The rates are assumptions, not measured production traffic. A run requires zero failed requests and
the exact expected journey completions. Latency is reported but not gated, because no latency targets
have been agreed.

During the run, monitor queue depth and age, dead-letter queues, worker health and CPU, and database
load. Record any monitoring gaps rather than treating missing samples as zero.

### Results

Recovery checkpoints, raw Gatling logs and reports are stored privately in the NFT seed bucket, not in
GitHub artifacts. The workflow summary gives authorised operators the command to download the
report. Do not attach checkpoints, raw logs or reports to public issues, pull requests or artifacts.

### Failed runs and recovery

Recovery runs even if the load test fails. It only resets the database and restarts writers when it
can prove the state belongs to this run; otherwise it leaves writers stopped for an operator.

If recovery fails or is interrupted:

- Rerun only the failed jobs in the same run (`gh run rerun <run-id> --failed`). Do not rerun the
  dataset restore or workload; start a fresh run for those.
- Do not start another run, resize or Terraform apply until the environment is verified.
- Never remove a Terraform state lock as part of recovery.
- The **Reset Database - NFT** workflow with `verify-only` checks the QA baseline without changing it.

To inspect a run's recovery state privately, use an approved NFT operator AWS profile:

```sh
export AWS_PROFILE='<approved NFT profile>'
export AWS_REGION=eu-west-2
export GITHUB_RUN_ID=<run id>
export GITHUB_RUN_ATTEMPT=<attempt>
export RUNNER_TEMP="$HOME/.cache/prsdb-nft-recovery-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"
mkdir -p -m 700 "$RUNNER_TEMP"
node scripts/performance-tests/nft-recovery-state.mjs download
node scripts/performance-tests/nft-recovery-state.mjs select
```

## Generating a new seed

Generate a new seed dump only when the existing one is no longer suitable, for example after fixture
or certificate changes, or migrations it cannot be upgraded through. Run **Generate NFT seed dump**
from `prsdb-infra` `main`. It does not switch the restore task automatically: verify the new dump and
its manifest, update the restore task definition and policies in `prsdb-infra` to pin them, and keep
the previous seed until the new one is verified.

## Limitations

- Paid registration and council reads cover a subset of variants, and EPC-dependent scenarios are
  excluded.
- The email and scan-result worker checks do not prove the real virus-scanning path works.
- NFT uses a production-sized database during the run, but its data and storage history differ from
  production.

## Spike preparation and validation

The spike uses journeys and messages from its workflow revision and requires the application revision to match.
Record the workflow and selected workload SHAs and deployed application and worker image digests separately.
The previously investigated NFT run used application `d90b9f2bdbc2ac47835bb08ccd38231bfc41eddd`.

These are shared journey sources: a normal run on this branch that selects the current workflow SHA also checks the
One Login callback destination and resolves the organisation landlord-number label from the message bundle. This is
stricter than the previous normal callback check.

The merged main-baseline journeys expect a redirect at the landlord registration start route; the historical
application pin above serves an HTML page instead. Spike dispatch is deliberately blocked before AWS operations until
a compatible candidate application and workload are reviewed and pinned. Do not remove the guard while keeping the
old application pin. Main's GOV.UK Pay mock stores payment state in memory per application task, so paid journeys
cannot be assumed reliable when mock requests reach different tasks; assess this limitation before a live test.

The protected NFT environment must provide `NFT_SPIKE_RESTORE_CONTRACT` as the reviewed JSON output of the
corresponding infrastructure `spike_restore_contract`. The workflow independently checks the exact approved task ARN,
dump identity and certificate binding before stopping writers. The reviewed contract supplies the exact active task
revision in the dedicated NFT spike family; any supplied override and the recovery checkpoint must match it. Revision
`:1` remains rejected. The current seed is valid only from `2026-12-10T00:00:00Z` inclusive to
`2026-12-11T00:00:00Z` exclusive. A missing, altered, stale or insufficient-window contract blocks the long spike.
The check before writer shutdown and immediately before load requires 190 minutes remaining: the performance job's
180-minute timeout plus a 10-minute cancellation and clock margin. This covers the scheduled phases and the bounded
job's warmup and drain; changing the job timeout requires changing and testing the guard. Once the original-app recovery
checkpoint exists, writer-stop recovery validates immutable task and seed identity without reapplying the run-window
guard. This lets post-load or partial-shutdown recovery proceed after expiry, while the guard remains fail-closed before
the first writer mutation. A replacement seed requires a separately reviewed contract and matching approved tuple. Do
not read Terraform state from the workload or extend the interval to make an old seed pass.

The workflow checks an authenticated protected team page before bulk invitation preparation. Its preparation receipts
report stage, expected and completed requests where measurable, outcome, run and contract identity and timestamps
without invitation tokens or URL queries. Fields unavailable from a report, including counts for workflow-only steps,
route, HTTP status and HTTP correlation ID, are explicitly unknown rather than guessed. A failed stage blocks its
dependent token exports and load. The summary separately labels
preparation failure, invalid or insufficient load, failed runtime or correctness checks, inconclusive attribution and
QA recovery failure, allowing multiple labels. A failed correctness check does not establish whether the application,
simulator or harness caused it. Recovery includes app, worker, QA and schedule outcomes and never erases the original
failure.

For the long profile, the Gatling event log provides bounds on eligible request starts in each peak minute, including
failed requests. The phase anchor bounds the minute boundaries; unknown request names or uncertain boundaries can
make the comparison indeterminate. The `eligible_ok_lower` and `eligible_ko_lower` counts are only the known eligible
requests guaranteed to lie inside that minute, not totals or attribution of failures. A recorded request start is
generator-side evidence, not proof the application received it. Missing, incomplete or unsupported logs leave the
rate unproven. The existing comparison uses 12,000 eligible starts per minute for the proposed 200/second target;
that target and latency/business acceptance criteria still require agreement, and meeting it alone proves no capacity.
Short-profile rate is not assessed against this long-profile target.

The spike-start result uses the scheduled phase's anchor or a measured-scenario start, not warmup alone. A failed
process without such evidence leaves start unknown. A prepared run confirmed not to have started is reported as
`load_not_started`; a false or unknown start fails the spike stage even when the process exits successfully. Runtime
describes the Gatling process and report capture, not a proven application cause.

For focused local checks (Java 25 and installed project dependencies):

```bash
./gradlew performanceTest --tests '*OneLoginAuthenticationTests' --tests '*AuthenticationCacheHttpContractTests' \
  --tests '*OrganisationRegistrationHttpContractTests' --tests '*OrganisationOperationsHttpContractTests' \
  --tests '*OrganisationHttpContractTests' --tests '*RampScheduleTests' -x buildFrontendAssets --console=plain
node --test src/test/js/nftSpikeRestoreContract.test.js src/test/js/nftVpcRestore.test.js \
  src/test/js/nftPreparationReceipt.test.js \
  src/test/js/nftSpikeFixtures.test.js src/test/js/nftSpikeWorkflow.test.js src/test/js/nftGatlingOutput.test.js \
  src/test/js/nftSpikeRate.test.js src/test/js/nftSpikeResult.test.js
./gradlew ktlintGatlingSourceSetCheck --console=plain
actionlint .github/workflows/run-performance-tests.yml
```

These checks do not prove that the selected workload works against a deployed application or that fixtures
can be prepared twice. Before a live run, perform **two independent clean-reset rehearsals** against a
disposable restore of the exact approved seed: verify migrations and fixture/address consistency, export fresh
profile-sized unique fixture pools, run the authentication and protected-page preflight, prepare invitations, then
export and reconcile same-run tokens and counts. Reset from the immutable seed again before the second rehearsal; do
not reuse its mutated database. Retain sanitized receipts and separate recovery results. A full 15-minute emulation is
not required for this focused gate.

The long schedule contains 32 scheduled minutes excluding warmup, drain, preparation and restore, with 7,840
scheduled spike-plus-recovery journey starts and 70 to 420 starts per minute. Those figures are neither concurrent
users nor page requests per second. Two clean rehearsals establish neither NFT capacity nor live-provider capacity:
an authorized live run still needs measured eligible per-minute load, generator and service health, functional
outcomes and independently verified QA recovery. Authentication simulator transport failures remain unattributed until
investigated.

