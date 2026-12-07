# Update the governing body journey map report

Generated 2026-12-07T16:59:39.616897100Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 17 | 25 | 31 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 19 | 18 | 1 | 0 |

### Arrows not walked

| From | Outcome | To |
|------|---------|----|
| remove-governing-body-member | NO_MEMBERS | governing-body-check-your-answers |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| remove-governing-body-member | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address, start | no |
| organisation-governing-body-member-address/address-in-uk | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address | no |
| organisation-governing-body-member-address/lookup-address | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address | no |
| organisation-governing-body-member-address/select-address | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address | no |
| internal:HasAnyGovBodyMembersStep@task:OrgGovBodyMembersTask | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address, remove-governing-body-member, start | no |
