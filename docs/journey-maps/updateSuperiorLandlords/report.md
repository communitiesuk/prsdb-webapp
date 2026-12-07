# Update a property's superior landlords journey map report

Generated 2026-12-07T16:56:15.178869700Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 16 | 25 | 37 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 28 | 26 | 2 | 2 |

### Arrows not walked

| From | Outcome | To |
|------|---------|----|
| superior-landlord-address/select-address | ADDRESS_ALREADY_REGISTERED | superior-landlords-list |
| internal:HasAnySuperiorLandlordsStep@task:SuperiorLandlordsTask>task:SuperiorLandlordsDetailsTask | SOME_MEMBERS | superior-landlords-list |

### Arrows that depend on earlier answers

The routing code for these arrows also reads the journey state listed, so with other earlier answers they can lead elsewhere. Where they lead is only known once walked.

| From | Outcome | Walked | Reads |
|------|---------|--------|-------|
| anyone-in-ownership-chain | NO | yes | outcome:anyone-in-ownership-chain, outcome:internal:SuperiorLandlordsUpdateRoutingStep, outcome:start, step:anyone-in-ownership-chain, superiorLandlordsInitialised |
| internal:SuperiorLandlordsBackRoutingStep@task:SuperiorLandlordsTask | SOME_MEMBERS | yes | outcome:anyone-in-ownership-chain, outcome:internal:SuperiorLandlordsUpdateRoutingStep, outcome:start, step:anyone-in-ownership-chain, superiorLandlordsInitialised |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| anyone-in-ownership-chain | start | no |
| remove-superior-landlord | start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
| superior-landlord-provide-details | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlords-list | no |
| superior-landlord-contact-type | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| superior-landlord-address/address-in-uk | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| superior-landlord-address/lookup-address | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| superior-landlord-address/select-address | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| internal:SuperiorLandlordsUpdateRoutingStep | anyone-in-ownership-chain, remove-superior-landlord, start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
| internal:HasAnySuperiorLandlordsStep@task:SuperiorLandlordsTask>task:SuperiorLandlordsDetailsTask | remove-superior-landlord, start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
| internal:SuperiorLandlordsBackRoutingStep@task:SuperiorLandlordsTask | remove-superior-landlord, start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
