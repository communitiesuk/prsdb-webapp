# Reactivate a property journey map report

Generated 2026-12-07T17:11:10.579193500Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

| Pages | Variants | Edges | Gaps | Errors |
|-------|----------|-------|------|--------|
| 78 | 147 | 208 | 0 | 0 |

## Gaps

None.

## Errors

None.

## Variants not captured

These pages had more variants than the generator keeps for each page.

| Node | Variants not captured |
|------|-----------------------|
| check-answers | 22 |

## Routing code

Every arrow the journey's routing code defines between pages and decisions, for every outcome.

| Arrows | Walked | Not walked | Depend on earlier answers |
|--------|--------|------------|---------------------------|
| 110 | 96 | 14 | 14 |

### Arrows not walked

| From | Outcome | To |
|------|---------|----|
| licensing-type | PROVIDE_LATER | provide-licensing-later |
| provide-licensing-later | COMPLETE | depends on earlier answers |
| has-gas-supply | PROVIDE_LATER | provide-gas-safety-certificate-later |
| provide-gas-safety-certificate-later | COMPLETE | check-gas-safety-answers |
| has-electrical-safety | PROVIDE_THIS_LATER | provide-electrical-safety-certificate-later |
| provide-electrical-safety-certificate-later | COMPLETE | check-electrical-safety-answers |
| has-epc | PROVIDE_LATER | provide-epc-later |
| provide-epc-later | COMPLETE | check-epc-answers |
| number-of-households | PROVIDE_THIS_LATER | provide-tenancy-details-later |
| provide-tenancy-details-later | COMPLETE | depends on earlier answers |
| internal:HasAnyInCollectionStep@section:propertyCompliance.electricalSafetyTask.sectionHeading>task:ElectricalSafetyTask>task:ElectricalSafetyDetailsTask#2 | NO_MEMBERS | eicr-file-upload |
| internal:HasAnyInCollectionStep@section:propertyCompliance.electricalSafetyTask.sectionHeading>task:ElectricalSafetyTask>task:ElectricalSafetyDetailsTask#2 | SOME_MEMBERS | check-eicr-uploads |
| internal:PropertyOccupiedCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask | NO | epc-expired |
| internal:PaymentStatusCheckStep@task:PaymentTask | QUOTE_EXPIRED | payment-summary |

### Arrows that depend on earlier answers

The routing code for these arrows also reads the journey state listed, so with other earlier answers they can lead elsewhere. Where they lead is only known once walked.

| From | Outcome | Walked | Reads |
|------|---------|--------|-------|
| info | PROPERTY_AVAILABLE | yes | requiredTaskTypes |
| licensing-type | NO_LICENSING | yes | requiredTaskTypes |
| selective-licence | COMPLETE | yes | requiredTaskTypes |
| hmo-mandatory-licence | COMPLETE | yes | requiredTaskTypes |
| hmo-additional-licence | COMPLETE | yes | requiredTaskTypes |
| provide-licensing-later | COMPLETE | no | requiredTaskTypes |
| check-gas-safety-answers | COMPLETE | yes | requiredTaskTypes |
| check-electrical-safety-answers | COMPLETE | yes | requiredTaskTypes |
| check-epc-answers | COMPLETE | yes | requiredTaskTypes |
| number-of-people | COMPLETE | yes | outcome:check-eic-uploads, outcome:check-eicr-uploads, outcome:check-electrical-safety-answers, outcome:check-epc-answers, outcome:check-epc-details, outcome:check-gas-safety-answers, outcome:check-gas-safety-certificate-uploads, outcome:confirm-epc-details, outcome:eic-expired, outcome:eic-expiry-date, outcome:eic-file-upload, outcome:eic-issue-date, outcome:eicr-expired, outcome:eicr-expiry-date, outcome:eicr-file-upload, outcome:electrical-safety-certificate-missing, outcome:epc-exemption, outcome:epc-expired, outcome:epc-in-date-at-start-of-tenancy-check, outcome:epc-missing, outcome:epc-not-found, outcome:epc-superseded, outcome:exit:task:ElectricalSafetyDetailsTask, outcome:exit:task:ElectricalSafetyTask, outcome:exit:task:EpcDetailsTask, outcome:exit:task:EpcTask, outcome:exit:task:GasSafetyDetailsTask, outcome:exit:task:GasSafetyTask, outcome:exit:task:LicensingTask, outcome:find-your-epc, outcome:gas-safety-certificate-expired, outcome:gas-safety-certificate-file-upload, outcome:gas-safety-certificate-issue-date, outcome:gas-safety-certificate-missing, outcome:has-electrical-safety, outcome:has-epc, outcome:has-gas-safety, outcome:has-gas-supply, outcome:has-mees-exemption, outcome:hmo-additional-licence, outcome:hmo-mandatory-licence, outcome:info, outcome:internal:EpcAgeCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:internal:EpcEnergyRatingCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:internal:EpcLookupByUprnStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:internal:PropertyOccupiedCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:is-epc-required, outcome:licensing-type, outcome:low-energy-rating, outcome:mees-exemption, outcome:number-of-households, outcome:provide-electrical-safety-certificate-later, outcome:provide-epc-later, outcome:provide-gas-safety-certificate-later, outcome:provide-licensing-later, outcome:selective-licence, outcome:start, requiredTaskTypes, step:info |
| provide-tenancy-details-later | COMPLETE | no | outcome:check-eic-uploads, outcome:check-eicr-uploads, outcome:check-electrical-safety-answers, outcome:check-epc-answers, outcome:check-epc-details, outcome:check-gas-safety-answers, outcome:check-gas-safety-certificate-uploads, outcome:confirm-epc-details, outcome:eic-expired, outcome:eic-expiry-date, outcome:eic-file-upload, outcome:eic-issue-date, outcome:eicr-expired, outcome:eicr-expiry-date, outcome:eicr-file-upload, outcome:electrical-safety-certificate-missing, outcome:epc-exemption, outcome:epc-expired, outcome:epc-in-date-at-start-of-tenancy-check, outcome:epc-missing, outcome:epc-not-found, outcome:epc-superseded, outcome:exit:task:ElectricalSafetyDetailsTask, outcome:exit:task:ElectricalSafetyTask, outcome:exit:task:EpcDetailsTask, outcome:exit:task:EpcTask, outcome:exit:task:GasSafetyDetailsTask, outcome:exit:task:GasSafetyTask, outcome:exit:task:LicensingTask, outcome:find-your-epc, outcome:gas-safety-certificate-expired, outcome:gas-safety-certificate-file-upload, outcome:gas-safety-certificate-issue-date, outcome:gas-safety-certificate-missing, outcome:has-electrical-safety, outcome:has-epc, outcome:has-gas-safety, outcome:has-gas-supply, outcome:has-mees-exemption, outcome:hmo-additional-licence, outcome:hmo-mandatory-licence, outcome:info, outcome:internal:EpcAgeCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:internal:EpcEnergyRatingCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:internal:EpcLookupByUprnStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:internal:PropertyOccupiedCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask, outcome:is-epc-required, outcome:licensing-type, outcome:low-energy-rating, outcome:mees-exemption, outcome:number-of-households, outcome:provide-electrical-safety-certificate-later, outcome:provide-epc-later, outcome:provide-gas-safety-certificate-later, outcome:provide-licensing-later, outcome:selective-licence, outcome:start, requiredTaskTypes, step:info |
| rent-amount | COMPLETE | yes | requiredTaskTypes |
| internal:ReactivationRouteStep | FREE | yes | propertyOwnershipId |
| internal:PaymentStatusCheckStep@task:PaymentTask | SUCCESS | yes | propertyOwnershipId |

## Decisions and the answers they read

| Decision | Steps whose answers it reads | Reads every answer |
|----------|------------------------------|--------------------|
| info | payment-return | no |
| remove-gas-safety-certificate-upload | gas-safety-certificate-file-upload | no |
| remove-eic-upload | eic-file-upload | no |
| remove-eicr-upload | eicr-file-upload | no |
| internal:EpcLookupByUprnStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask | start | no |
| internal:EpcAgeCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask | check-epc-details, confirm-epc-details, epc-superseded | no |
| internal:EpcEnergyRatingCheckStep@section:propertyCompliance.epcTask.sectionHeading>task:EpcTask>task:EpcDetailsTask | check-epc-details, confirm-epc-details, epc-superseded | no |
| internal:HasMissingComplianceStep | check-epc-details, confirm-epc-details, eic-issue-date, eicr-expiry-date, epc-exemption, epc-in-date-at-start-of-tenancy-check, epc-superseded, gas-safety-certificate-issue-date, has-electrical-safety, has-epc, has-gas-safety, has-gas-supply, mees-exemption, start | no |
| internal:ReactivationRouteStep | check-answers, confirm-missing-compliance | no |
| internal:PaymentStatusCheckStep@task:PaymentTask | payment-return, payment-summary | no |
| internal:EpcLookupByUprnStep@task:EpcDetailsTask | start | no |
| internal:EpcAgeCheckStep@task:EpcDetailsTask | check-epc-details, confirm-epc-details, epc-superseded | no |
| internal:EpcEnergyRatingCheckStep@task:EpcDetailsTask | check-epc-details, confirm-epc-details, epc-superseded | no |
