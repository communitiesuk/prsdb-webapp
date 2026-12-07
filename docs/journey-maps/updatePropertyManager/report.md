# Update a property's manager journey map report

Generated 2026-12-07T16:55:34.635974300Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 7 | 11 | 15 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 9 | 9 | 0 | 2 |

### Arrows that depend on earlier answers

The routing code for these arrows also reads the journey state listed, so with other earlier answers they can lead elsewhere. Where they lead is only known once walked.

| From | Outcome | Walked | Reads |
|------|---------|--------|-------|
| property-manager | NO | yes | outcome:internal:PropertyManagerUpdateRoutingStep, outcome:property-manager, outcome:start, propertyManagerInitialised, step:property-manager, step:property-manager-details |
| check-property-manager | COMPLETE | yes | outcome:internal:PropertyManagerUpdateRoutingStep, outcome:property-manager, outcome:start, propertyManagerInitialised, step:property-manager, step:property-manager-details |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| property-manager | start | no |
| remove-property-manager | property-manager-details, start | no |
| internal:PropertyManagerUpdateRoutingStep | property-manager, property-manager-details, remove-property-manager, start | no |
