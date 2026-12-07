# Update a property's manager journey map

Generated 2026-12-07T16:55:34.635974300Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    n0["Property manager"]
    n1["Provide your property manager’s details"]
    n2["You’ve added a property manager (2 variants)"]
    n3(["1 Example Road EG1 1AA England (3 variants)"])
    n4["Are you sure you want to remove Jane Smith? (2 variants)"]
    n5["Check your answers"]
    n6(["Sorry, there is a problem with the service"])
    n7{"Property manager update routing"}
    n8{"Start property manager update"}
    journeyStart -->|"Change Are you using a property manager?"| n8
    journeyStart -->|"Add, change or remove the property manager"| n2
    n0 -->|"Yes"| n1
    n0 -->|"No, I manage this property (or another joint landlord does)"| n5
    n1 --> n2
    n2 -->|"Confirm and submit update"| n3
    n2 -->|"Change"| n1
    n2 -->|"Remove"| n4
    n4 -->|"Yes"| n0
    n4 -->|"No / Cancel"| n2
    n5 -->|"Confirm and submit update"| n3
    n5 -->|"Change Are you using a property manager?"| n0
    n2 -->|"Confirm and submit update"| n6
    n5 -->|"Confirm and submit update"| n6
    n7 -->|"Has property manager"| n2
    n7 -->|"No property manager added"| n0
    n8 -.-> n7
    classDef gap fill:#f3f2f1,stroke:#b1b4b6,stroke-dasharray: 5 5,color:#505a5f
    classDef decision fill:#fff7bf,stroke:#b58840
    classDef terminal fill:#cce2d8,stroke:#00703c
    classDef change stroke:#1d70b8,stroke-width:3px
    classDef journey fill:#d2e2f1,stroke:#1d70b8,stroke-width:2px
    classDef shared fill:#f3f2f1,stroke:#505a5f
    classDef startNode fill:#00703c,stroke:#00703c,color:#ffffff
    classDef entryPoint stroke:#00703c,stroke-width:4px
    class journeyStart startNode
    class n2 entryPoint
    class n3 terminal
    class n6 terminal
    class n7 decision
    class n8 decision
    class n8 entryPoint
```

## Pages

### Property manager

`property-manager` · PropertyManagerStepConfig

[![v1](img/property-manager/v1.thumb.jpg)](img/property-manager/v1.jpg)

Shown on the default route


### Provide your property manager’s details

`property-manager-details` · PropertyManagerDetailsStepConfig

[![v1](img/property-manager-details/v1.thumb.jpg)](img/property-manager-details/v1.jpg)

Shown on the default route


### You’ve added a property manager

`check-property-manager` · CheckPropertyManagerStepConfig

[![v1](img/check-property-manager/v1.thumb.jpg)](img/check-property-manager/v1.jpg)

Shown on the default route

[![v2](img/check-property-manager/v2.thumb.jpg)](img/check-property-manager/v2.jpg)

Shown when Starting point: Property has a manager


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown when You’ve added a property manager: Confirm and submit update

[![v2](img/landlord_property-details_1/v2.thumb.jpg)](img/landlord_property-details_1/v2.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does); Check your answers: Confirm and submit update

[![v3](img/landlord_property-details_1/v3.thumb.jpg)](img/landlord_property-details_1/v3.jpg)

Shown when Starting point: Property has a manager; You’ve added a property manager: Confirm and submit update


### Are you sure you want to remove Jane Smith?

`remove-property-manager` · RemovePropertyManagerStepConfig

[![v1](img/remove-property-manager/v1.thumb.jpg)](img/remove-property-manager/v1.jpg)

Shown on the default route

[![v2](img/remove-property-manager/v2.thumb.jpg)](img/remove-property-manager/v2.jpg)

Shown when Starting point: Property has a manager


### Check your answers

`check-your-answers` · UpdatePropertyManagerCheckYourAnswersStepConfig

[![v1](img/check-your-answers/v1.thumb.jpg)](img/check-your-answers/v1.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does)


### Sorry, there is a problem with the service

`/error/update-conflict-error`

[![v1](img/error_update-conflict-error/v1.thumb.jpg)](img/error_update-conflict-error/v1.jpg)

Shown when Starting point: Property has a manager; Are you sure you want to remove Pat Manager?: No; You’ve added a property manager: Confirm and submit update

