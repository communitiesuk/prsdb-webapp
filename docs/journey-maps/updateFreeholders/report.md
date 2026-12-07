# Update a property's freeholders journey map report

Generated 2026-12-07T16:52:51.251143200Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 14 | 20 | 27 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 21 | 18 | 3 | 0 |

### Arrows not walked

| From | Outcome | To |
|------|---------|----|
| remove-freeholder | NO_MEMBERS | /landlord/property-details/1 |
| freeholder-address/select-address | ADDRESS_ALREADY_REGISTERED | freeholders-list |
| internal:HasAnyFreeholdersStep@task:FreeholdersDetailsTask | NO_MEMBERS | freeholder-provide-details |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| remove-freeholder | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, start | no |
| freeholder-provide-details | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholders-list | no |
| freeholder-contact-type | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| freeholder-address/address-in-uk | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| freeholder-address/lookup-address | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| freeholder-address/select-address | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-email, freeholder-provide-details, freeholders-list | no |
| internal:HasAnyFreeholdersStep@task:FreeholdersDetailsTask | freeholder-address/manual-address, freeholder-address/non-uk-address, freeholder-address/select-address, freeholder-email, freeholder-provide-details, remove-freeholder, start | no |
