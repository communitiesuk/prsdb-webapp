# Update whether the organisation is registered with Companies House journey map report

Generated 2026-12-07T16:58:32.265231600Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 19 | 36 | 44 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 29 | 29 | 0 | 2 |

### Arrows that depend on earlier answers

The routing code for these arrows also reads the journey state listed, so with other earlier answers they can lead elsewhere. Where they lead is only known once walked.

| From | Outcome | Walked | Reads |
|------|---------|--------|-------|
| organisation-companies-house-interruption | COMPLETE | yes | outcome:internal:InitialiseGovBodyMembersStep@task:UpdateCompaniesHouseTask, outcome:internal:OrgCompaniesHouseUpdateRoutingStep@task:UpdateCompaniesHouseTask, outcome:organisation-companies-house, step:organisation-companies-house |
| internal:GovBodyMembersBackRoutingStep@task:UpdateCompaniesHouseTask | NO_MEMBERS | yes | outcome:internal:OrgCompaniesHouseUpdateRoutingStep@task:UpdateCompaniesHouseTask |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| remove-governing-body-member | organisation-companies-house, organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address | no |
| organisation-governing-body-member-address/address-in-uk | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address | no |
| organisation-governing-body-member-address/lookup-address | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address | no |
| organisation-governing-body-member-address/select-address | organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address | no |
| internal:OrgCompaniesHouseUpdateRoutingStep@task:UpdateCompaniesHouseTask | organisation-companies-house | no |
| internal:HasAnyGovBodyMembersStep@task:UpdateCompaniesHouseTask>task:OrgGovBodyMembersTask | organisation-companies-house, organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address, remove-governing-body-member | no |
| internal:GovBodyMembersBackRoutingStep@task:UpdateCompaniesHouseTask | organisation-companies-house, organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address, remove-governing-body-member | no |
| internal:HasAnyGovBodyMembersStep@task:OrgGovBodyMembersTask | organisation-companies-house, organisation-governing-body-member-address/manual-address, organisation-governing-body-member-address/non-uk-address, organisation-governing-body-member-address/select-address, remove-governing-body-member | no |
