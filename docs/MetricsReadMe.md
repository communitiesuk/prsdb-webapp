# Metrics

The system operator metrics page (`/system-operator/metrics`) shows a single summary list combining:

- **Service usage metrics** — landlord/property registration counts and registration-to-first-property-association
  percentiles, from the database (`MetricsService`).
- **Journey completion rates** — from the Plausible Stats API (`PlausibleMetricsService`, see
  [AnalyticsReadMe](AnalyticsReadMe.md)).
- **Transaction counts** — completed transactions from the Plausible `Transaction` custom event
  (`PlausibleMetricsService`), described below.
- **Cost metrics** — account-wide AWS costs from Cost Explorer (`CostExplorerMetricsService`), described
  below. Cost per transaction combines the Cost Explorer cost with the Plausible transaction count.
- **Infrastructure metrics** — from Amazon CloudWatch (`CloudWatchMetricsService`), described below.
- **Payment metrics** — payment counts and amounts from the `payment` table, and successful payments by card
  type from the GOV.UK Pay search payments API (`PaymentMetricsService`), described below.
- **Uptime** — the last 30 days' uptime from Sentry (`UptimeMetricsService`), regardless of the reporting period,
  described below.

The page (`MetricsController`) shows no rows until the operator submits a **reporting period** (From/To
dates); on submit, eight metric queries are run (seven for that period, plus uptime for the last 30 days) and
their results are rendered as one combined summary list (`getMetricRows`). Counts are formatted as integers,
durations via `MetricsDurationHelper`, rates/utilisations as `0.00%`, uptime as `0.000%`, ElastiCache ECPU
consumption as a numeric
`0.00` count, and payment amounts as `£0.00`. Any value that is missing — or whose upstream call failed — renders as **"No data"**
rather than erroring the page. Row labels come from `messages/metrics.yml` (`metrics.rows.*`).

## Dashboard rows

The summary list contains 37 rows, in display order:

| # | Dashboard label | Source | Derivation |
|---|-----------------|--------|------------|
| 1 | Uptime (last 30 days) | Sentry (`UptimeMetricsService`) | `success ÷ (success + failureIncident)` over the 30 days up to now, rounded down to 3 decimal places. See [Sentry uptime](#sentry-uptime). |
| 2 | Number of registrations (landlords) | Database (`MetricsService`) | Landlords created in the period. |
| 3 | Landlords verified by One Login | Database (`MetricsService`) | Landlords created in the period with `isVerified = true`. |
| 4 | Number of properties | Database (`MetricsService`) | Property ownerships created in the period. |
| 5 | Number of properties with more than one landlord | Database (`MetricsService`) | Properties with links to at least two distinct landlords created in the period. |
| 6 | Number of properties with at least one organisational landlord | Database (`MetricsService`) | Distinct properties with a link to an organisational landlord created in the period. |
| 7 | Number of landlords with at least 1 property | Database (`MetricsService`) | Distinct landlords whose ownership link was created in the period. |
| 8 | Number of landlords with exactly 1 property | Database (`MetricsService`) | Landlords with exactly one ownership link created in the period. |
| 9 | Number of landlords with 2–9 properties | Database (`MetricsService`) | Landlords with two to nine ownership links created in the period. |
| 10 | Number of landlords with 10+ properties | Database (`MetricsService`) | Landlords with at least ten ownership links created in the period. |
| 11 | Median time between registration and first property registration or joining an existing property | Database (`MetricsService`) | Median (p50) of registration→earliest-ownership-link durations. |
| 12 | 90th percentile time between registration and first property registration or joining an existing property | Database (`MetricsService`) | p90 of the same durations. |
| 13 | 95th percentile time between registration and first property registration or joining an existing property | Database (`MetricsService`) | p95 of the same durations. |
| 14 | Landlord registration completion rate | Plausible Stats API (`PlausibleMetricsService.getCompletionRates`) | Unique **visitors** at the confirmation page ÷ start page. |
| 15 | Property registration completion rate | Plausible Stats API (`PlausibleMetricsService.getCompletionRates`) | **Page views** at confirmation ÷ start (a landlord may register several properties). |
| 16 | Local council user registration completion rate | Plausible Stats API (`PlausibleMetricsService.getCompletionRates`) | Unique **visitors** at confirmation ÷ privacy-notice page. |
| 17 | Peak memory utilisation | CloudWatch (`CloudWatchMetricsService`) | See [CloudWatch infrastructure metrics](#cloudwatch-infrastructure-metrics). |
| 18 | Average memory utilisation | CloudWatch (`CloudWatchMetricsService`) | See below. |
| 19 | Peak CPU utilisation | CloudWatch (`CloudWatchMetricsService`) | See below. |
| 20 | ElastiCache ECPU consumption | CloudWatch (`CloudWatchMetricsService`) | ECPUs consumed during the selected period; displayed as a number, not a percentage. |
| 21 | Client error rate (HTTP 4xx) | CloudWatch (`CloudWatchMetricsService`) | See below. |
| 22 | Server error rate (HTTP 5xx) | CloudWatch (`CloudWatchMetricsService`) | See below. |
| 23 | Total number of transactions | Plausible (`PlausibleMetricsService.getTransactionCounts`) | See [Transaction counts](#transaction-counts). |
| 24 | Total AWS cost | Cost Explorer (`CostExplorerMetricsService`) | Account-wide daily `UnblendedCost` summed for the selected period. |
| 25 | Cost per transaction | Cost Explorer and Plausible (`CostExplorerMetricsService`, `PlausibleMetricsService.getTransactionCounts`) | Total AWS cost ÷ total transactions; **No data** when the transaction count is zero. |
| 26 | Number of successful payments | Database (`PaymentMetricsService`) | Payments started in the period with status `SUCCEEDED`. See [Payment metrics](#payment-metrics). |
| 27 | Number of failed payments | Database (`PaymentMetricsService`) | Payments started in the period with status `FAILED`, including abandoned payments. See below. |
| 28 | Total value of successful payments | Database (`PaymentMetricsService`) | Sum of the amounts of the successful payments; `£0.00` when there are none. |
| 29 | Average value of successful payments | Database (`PaymentMetricsService`) | Mean amount of the successful payments; **No data** when there are none. |
| 30–37 | Number of successful payments by card type: Visa, Mastercard, American Express, Maestro, Diners Club, Discover, JCB, UnionPay | GOV.UK Pay search payments API (`PaymentMetricsService.getSuccessfulPaymentCountsByCardBrand`) | Payments started in the period that GOV.UK Pay reports as `success` with that card brand, online and MOTO accounts combined. See [Payments by card type](#payments-by-card-type). |

> **Completion rates** use visitors for landlord and local council user registration but page views for
> property registration, because a single landlord may register multiple properties. This is surfaced on
> the page via `metrics.completionRateExplanation`.

## Transaction counts

Completed transactions — registrations, deregistrations, updates, switch-to-individual, accepting a
joint landlord invitation, leaving a property as a joint landlord, and reactivating a property — are
counted from a dedicated Plausible `Transaction` custom event. The event
is fired by a button press on each journey's final commit step: the commit button is rendered from a
fragment tagged `data-plausible-event="Transaction"` (`transactionSubmitButton` / `transactionWarningButton`).
For reporting periods before the configured cutover date (`plausible.transaction-event-start-date`) the
legacy Flow event is used instead. See [AnalyticsReadMe](AnalyticsReadMe.md) and `PlausibleMetricsService`
for details.

### Known coverage gaps

Some journeys, or paths through them, are intentionally not counted. In each case there is no place to
fire the event exactly once per completion, and the project's standing preference is to **under-count
rather than over-count**.

#### Landlord deregistration with no registered properties

A landlord who has **no registered properties** deregisters via the `are-you-sure` page, which goes
straight to the internal deregistration step and skips the `reason` page that carries the `Transaction`
tag. There is no clean place to fire the event for this path: the `are-you-sure` page is a yes/no
question (so its button would fire the event even when the user chooses *not* to proceed), and the
deregistration step itself has no button to tag.

**Decision:** these deregistrations are intentionally **not counted**. The volume is expected to be
minimal (a landlord with no properties leaving the service) and there is no clean solution that avoids
over-counting. Landlord deregistrations where the landlord *does* have properties, and all property
deregistrations, are counted as normal.

#### Cancelling a joint landlord invitation

The `cancelJointLandlordInvitation` journey's only button is on its `are-you-sure` page, and the
following `cancelInvitationStep` is internal with no button.

**Decision:** cancelled invitations are intentionally **not counted**, for the same reason as above —
there is no place to fire the event that does not also fire it when the user answers "no".

#### Removing a letting agent or property manager

The `cancelLettingAgentDelegation` journey's only button is on its `are-you-sure` page, and the
following `removeDelegationStep` is internal with no button.

**Decision:** removals are intentionally **not counted**, for the same reason as above. Note that the
corresponding *delegation* journey (`allowLettingAgentForm`) **is** counted, so delegations will
appear in the metrics while removals will not.

#### Landlord address updates

The landlord address update journey commits on either `select-address` (a looked-up address was
chosen) or `manual-address` (reached by choosing "Add address manually" on the select-address page,
or when the lookup found no addresses). Tagging a step's button is a render-time decision, taken
before the user's radio selection is known, so tagging both steps would fire `Transaction` twice for
a single update whenever the user reaches `manual-address` *via* `select-address`.

**Decision:** address updates are intentionally **not counted**. Tagging only `manual-address` would
count an arbitrary subset (missing the common "pick an address from the list" route), and suppressing
the event with JavaScript keyed on the selected radio would introduce a new tagging mechanism for a
single path. Under-counting was preferred to double-counting. The other four landlord detail updates
(name, email, phone number and date of birth) are counted as normal.

Note that `forms/selectAddressForm.html` and `forms/manualAddressForm.html` are shared with the
landlord registration, property registration, governing body member address and trustee address
journeys, so any future fix must tag the update journey without affecting those.

#### Occupancy updates

The occupancy update journey ends on a check-your-answers page and — where a property is currently
occupied *and* delegated to a letting agent — shows an "are you sure" interruption before it, because
making the property unoccupied removes the letting agent from the registration. The check-your-answers
page is the commit step on every variant of that journey, and is the only step that carries the tag
(because it uses `forms/checkAnswersForm`).

## Cost and cost per transaction

The deployed `AwsCostExplorerMetricsClient` calls Cost Explorer's `GetCostAndUsage` operation in
`us-east-1`. Its query is account-wide: it has no tag, service, or resource filter and no grouping. It
uses `DAILY` granularity and the `UnblendedCost` metric.

The request intentionally omits `BillingViewArn`. Cost Explorer therefore returns the costs available
to the hosting AWS account, which is the dashboard's required scope.

The dashboard reporting range is inclusive in UK time. Cost Explorer's end date is exclusive, so the
client sends the selected end date plus one day. It follows all pagination tokens, sums the returned daily
cost strings with `BigDecimal`, and returns one consistent currency unit. Valid zero and negative costs
are preserved.

Costs are displayed to two decimal places as `amount CURRENCY`. If any returned daily result is estimated,
both the total-cost and cost-per-transaction rows are marked `(estimated)`. A cost-source failure or an
invalid response makes both rows **"No data"** without hiding the other metrics. When the transaction
count is zero, the total AWS cost still displays, while cost per transaction is **"No data"**.

### Operational prerequisites

Cost Explorer must be enabled manually in AWS Billing and Cost Management; it cannot be enabled by API.
Current-month data usually takes about 24 hours to appear and refreshes at least daily. Recent and
current-month values may remain estimated until AWS completes billing reconciliation after month end. A
management account can also restrict a member account's access.

Live integration testing showed that, when `BillingViewArn` is omitted, AWS authorizes
`ce:GetCostAndUsage` against `arn:aws:ce:us-east-1:<account-id>:/GetCostAndUsage`. Infrastructure PR
[`communitiesuk/prsdb-infra#309`](https://github.com/communitiesuk/prsdb-infra/pull/309) must therefore
grant only the `ce:GetCostAndUsage` action with `Resource = "*"`. The wildcard resource applies only to
that action; it does not grant any other Cost Explorer or billing actions. The application does not
enumerate or inspect billing views and does not use the billing console, so it does not require
`billing:ListBillingViews`, `billing:GetBillingView`, or legacy `aws-portal:ViewBilling`.

## CloudWatch infrastructure metrics

`CloudWatchMetricsService` fetches the following six metrics for the selected date range via
`CloudWatchMetricsClient.getMetricStatistic`:

| Dashboard row                 | Namespace             | Metric             | Statistic | Dimensions                              | Region      |
|-------------------------------|-----------------------|--------------------|-----------|-----------------------------------------|-------------|
| Peak memory utilisation       | `AWS/ECS`               | `MemoryUtilization` | Maximum   | `ClusterName`, `ServiceName`            | `eu-west-2` |
| Average memory utilisation    | `AWS/ECS`               | `MemoryUtilization` | Average   | `ClusterName`, `ServiceName`            | `eu-west-2` |
| Peak CPU utilisation          | `AWS/ECS`               | `CPUUtilization`    | Maximum   | `ClusterName`, `ServiceName`            | `eu-west-2` |
| ElastiCache ECPU consumption  | `AWS/ElastiCache`       | `ElastiCacheProcessingUnits` | Sum       | `clusterId` (cache name)                 | `eu-west-2` |
| Client error rate (HTTP 4xx)  | `AWS/CloudFront`        | `4xxErrorRate`      | Average   | `DistributionId`, `Region=Global`       | `us-east-1` |
| Server error rate (HTTP 5xx)  | `AWS/CloudFront`        | `5xxErrorRate`      | Average   | `DistributionId`, `Region=Global`       | `us-east-1` |

Until the serverless cutover, the ElastiCache metric configuration defaults to the node-based
`CPUUtilization` metric, `CacheClusterId` dimension, and `Maximum` statistic. The task definition switches
these to `ElastiCacheProcessingUnits`, `clusterId` (the cache name), and `Sum` for Valkey Serverless.

> **CloudFront is special.** CloudFront only publishes its metrics to **`us-east-1`** with a
> `Region=Global` dimension, so they are queried through a separate `us-east-1` CloudWatch client
> (`cloudFrontCloudWatchClient` in `CloudWatchConfig`). All other metrics use the application's
> configured region (`eu-west-2`).

### Average statistics are volume-weighted

For `Average` metrics (the CloudFront 4xx/5xx error rates and average memory utilisation) the client
does **not** take a plain mean of the per-bucket averages — that "average of averages" is wrong for a
rate and is sensitive to how CloudWatch buckets the data. Instead it requests `SampleCount` alongside
`Average` and returns the volume-weighted mean:

```
Σ (average × sampleCount) / Σ sampleCount
```

This matches the AWS console's single-period `Average` and is invariant to the bucket size. It returns
**"No data"** when the total sample count is zero (or the result is non-finite).

### The query period is age-aware

CloudWatch retains 1-minute data for 15 days and 5-minute data for 63 days, and a requested `period`
must be a multiple of the finest resolution still available for the range. The client rounds the
bucket size (the range divided into ~60 buckets) **up** to a valid resolution based on the age of the
range start relative to now:

| Age of range start | Resolution used |
|--------------------|-----------------|
| ≤ 15 days          | 60s             |
| ≤ 63 days          | 300s            |
| > 63 days          | 3600s           |

with a 60-second floor. Without this, a fixed historic range would **drift** between refreshes: as
wall-clock time advances the range aged past a retention boundary, CloudWatch re-served it from a
coarser rollup, changing the datapoint set and — via the old average-of-averages — the displayed 2dp
value. The weighted average above and this age-aware period together keep an aged fixed range stable.

If a metric returns no data (or its AWS call fails) the service logs
`Failed to fetch CloudWatch metrics: ...` and **only that row** renders **"No data"** — each of the six
metrics is fetched in isolation, so one failing metric no longer blanks the others.

## Client selection by profile

There are two implementations of `CloudWatchMetricsClient`, selected by Spring profile so that
exactly one bean is active at a time:

| Implementation                 | Profile expression | Behaviour                                          |
|--------------------------------|--------------------|----------------------------------------------------|
| `StubCloudWatchMetricsClient`  | `local`            | Returns fixed stub values — **the local default**. |
| `AwsCloudWatchMetricsClient`   | `!local`           | Calls real CloudWatch via the AWS SDK.             |

So when you run locally you always get the stub, and **no AWS credentials are required**. Real
CloudWatch is only called in deployed (non-`local`) environments.

There are also two implementations of `CostExplorerMetricsClient`, selected by Spring profile so that
exactly one bean is active at a time:

| Implementation                   | Profile expression | Behaviour                                                   |
|----------------------------------|--------------------|-------------------------------------------------------------|
| `StubCostExplorerMetricsClient`  | `local`            | Returns `123.45 USD` marked as estimated.                   |
| `AwsCostExplorerMetricsClient`   | `!local`           | Calls Cost Explorer through the AWS SDK.                     |

The local stub does not confirm that Cost Explorer is enabled or populated in any environment; the AWS
client is used only in deployed (non-`local`) environments.

## Payment metrics

The payment rows come from our `payment` table (`PaymentMetricsService`). They count payments whose
`paymentCreatedAt` (when the landlord started the payment) is in the reporting period, and combine online
payments with payments taken over the phone (MOTO). How the counts are worked out is surfaced on the page
via `metrics.paymentsExplanation`.

Each payment is counted by its stored `PaymentStatus`:

| Status | Counted as | Meaning |
|--------|------------|---------|
| `SUCCEEDED` | Successful | The payment was taken and the registration or reactivation it paid for was applied. |
| `FAILED` | Failed | GOV.UK Pay reports the payment as failed: the card was declined, the payment provider errored, the user cancelled on the GOV.UK Pay page, or the user abandoned the payment. |
| `CANCELLED` | Not counted | Cancelled by our service, e.g. because the user started a newer payment or their changes were rejected. |
| `MANUAL_INTERVENTION` | Not counted | The payment may have been taken but not applied, and needs support to resolve it. |
| `CREATED`, `CANCELLING` | Not counted | The payment is still in progress or being cancelled. |

> **Most failed payments are likely to be abandoned ones.** When a user leaves the GOV.UK Pay page
> without paying, the payment stays `CREATED`. GOV.UK Pay expires it after 90 minutes. The payment
> reconciliation job (`PaymentReconciliationService.reconcilePayments`) marks it `CANCELLING` once it is
> older than `ABANDONED_PAYMENT_AGE_IN_HOURS`, but its cancel request fails because the payment has
> already expired. A later run reads the expired payment's status from GOV.UK Pay and stores it as
> `FAILED`. We don't store GOV.UK Pay's failure code, so abandoned payments can't be told apart from
> declined ones.

The total value is the sum of the successful payments' amounts (`£0.00` when there are none), and the
average is their mean amount (**No data** when there are none). Amounts are pro-rated, so they vary by
payment.

### Payments by card type

We don't store the card brand, so these rows come from the GOV.UK Pay search payments API
(`GovUkPayClient.countPayments`). For each of GOV.UK Pay's 8 card brands and each account (online and
MOTO), the service searches for `state=success` payments created in the period with `display_size=1`
and reads the response's `total`, so each refresh makes 16 calls. GOV.UK Pay's `to_date` is exclusive,
so one second is added to the period's end, and the client rounds both dates down to the second, as
GOV.UK Pay requires. Rate-limited calls are retried. If any call fails, the service logs the failure and
all 8 rows show **"No data"**, rather than a partial breakdown.

These counts can differ slightly from **Number of successful payments**:

- GOV.UK Pay reports a captured payment as successful even when we've stored it as
  `MANUAL_INTERVENTION`.
- GOV.UK Pay's search results are eventually consistent, so a very recent payment may be missing.

Locally, GOV.UK Pay is served by `MockGovUkPayController`, which pays every payment with a Visa card and
treats requests made with the MOTO API key as searches of the MOTO account. Its search only covers
payments it holds in memory, that is payments created through it or looked up since the app started, so
seeded payments such as the 2032 metrics cohort show as 0 in the card type rows.

## Sentry uptime

`SentryClient.getUptimeCheckCounts(start, end)` fetches uptime check counts for this environment's Sentry uptime
monitor from Sentry's
[uptime stats endpoint](https://docs.sentry.io/api/crons/retrieve-check-stats-for-an-organizations-uptime-monitors/)
(`GET /api/0/organizations/communitiesuk/uptime-stats/`). Sentry returns the counts in time buckets, and the client
sums them into:

| Count              | Meaning                                                                              |
|--------------------|--------------------------------------------------------------------------------------|
| `success`          | Checks that succeeded                                                                |
| `failure`          | Checks that failed outside an incident (below the monitor's failure threshold)       |
| `failureIncident`  | Checks that failed during an open incident (downtime)                                |
| `missedWindow`     | Checks that didn't run in their time window                                          |

Sentry's own uptime figure is `success / (success + failureIncident)`: missed windows and failures outside an
incident are treated as unknown, not downtime.

The metrics page shows this figure for the 30 days before the request, whatever reporting period is selected,
via `UptimeMetricsService`. It is rounded down to 3 decimal places so that any downtime never shows as `100.000%`,
and shows **No data** if the Sentry call fails or there are no successful or incident checks. This is surfaced on
the page via `metrics.uptimeExplanation`.

Locally, requests are served by `MockSentryController`, so no token is needed.

### Configuration

| Environment variable        | Source                                                  | Value                                                    |
|-----------------------------|---------------------------------------------------------|----------------------------------------------------------|
| `SENTRY_API_TOKEN`          | Secrets Manager `tf-<env>-prsdb-sentry-api-token`       | A Sentry token with the `org:read` scope                 |
| `SENTRY_UPTIME_MONITOR_ID`  | SSM parameter `<env>-prsdb-sentry-uptime-monitor-id`    | The number at the end of the uptime monitor's Sentry URL |

Each environment has its own uptime monitor in the `prsdb-webapp` Sentry project, so the monitor ID selects the
environment.

### API token

We use a **personal token** with **Organization: Read** only: one for production and one for non-production
environments. NFT has no uptime monitor, so its secret and monitor ID hold placeholders. A personal token stops
working if its owner leaves the Sentry organisation.
