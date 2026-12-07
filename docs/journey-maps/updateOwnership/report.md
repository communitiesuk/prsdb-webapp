# Update a property's ownership journey map report

Generated 2026-12-07T16:55:21.322812900Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 39 | 81 | 92 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Variants not captured

These pages had more variants than the generator keeps for each page.

| Node | Variants not captured |
|------|-----------------------|
| check-your-answers | 23 |

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 63 | 61 | 2 | 1 |

### Arrows not walked

| From | Outcome | To |
|------|---------|----|
| freeholder-address/select-address | ADDRESS_ALREADY_REGISTERED | freeholders-list |
| superior-landlord-address/select-address | ADDRESS_ALREADY_REGISTERED | superior-landlords-list |

### Arrows that depend on earlier answers

The routing code for these arrows also reads the journey state listed, so with other earlier answers they can lead elsewhere. Where they lead is only known once walked.

| From | Outcome | Walked | Reads |
|------|---------|--------|-------|
| internal:FreeholdersBackRoutingStep@task:OwnershipStructureTask>task:FreeholdersTask | SOME_MEMBERS | yes | outcome:exit:task:OwnershipTypeTask, outcome:freehold-type, outcome:internal:OwnershipStructureRoutingStep@task:OwnershipStructureTask, outcome:ownership-kind, outcome:owns-property, outcome:start, step:owns-property |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| remove-freeholder | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders, start | no |
| freeholder-provide-details | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholders-list | no |
| freeholder-contact-type | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| freeholder-address/address-in-uk | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| freeholder-address/lookup-address | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| freeholder-address/select-address | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| remove-superior-landlord | start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
| superior-landlord-provide-details | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlords-list | no |
| superior-landlord-contact-type | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| superior-landlord-address/address-in-uk | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| superior-landlord-address/lookup-address | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| superior-landlord-address/select-address | superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-email, superior-landlord-provide-details, superior-landlords-list | no |
| internal:OwnershipStructureRoutingStep@task:OwnershipStructureTask | freehold-type, ownership-kind, owns-property | no |
| internal:HasAnyFreeholdersStep@task:OwnershipStructureTask>task:FreeholdersTask>task:FreeholdersDetailsTask | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders, remove-freeholder, start | no |
| internal:HasAnySuperiorLandlordsStep@task:OwnershipStructureTask>task:SuperiorLandlordsTask>task:SuperiorLandlordsDetailsTask | remove-superior-landlord, start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
| internal:FreeholdersBackRoutingStep@task:OwnershipStructureTask>task:FreeholdersTask | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders, remove-freeholder, start | no |
| internal:SuperiorLandlordsBackRoutingStep@task:OwnershipStructureTask>task:SuperiorLandlordsTask | remove-superior-landlord, start, superior-landlord-address/manual-address, superior-landlord-address/non-uk-address, superior-landlord-address/select-address, superior-landlord-email, superior-landlord-provide-details | no |
