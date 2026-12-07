# Deactivate a property journey map

Generated 2026-12-07T17:02:27.490653300Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    n0["Are you sure you want to deactivate this property?"]
    n1(["1 Example Road EG1 1AA England"])
    n2["Check these actions before you deactivate 1, Example Road, EG1 1AA"]
    n3["Deactivating a property when it has joint landlords"]
    n4{"Check can deactivate"}
    n5{"Has pending invitations"}
    journeyStart -->|"Deactivate this property"| n4
    n0 --> n1
    n2 --> n0
    n4 -->|"Single landlord"| n5
    n4 -->|"Has joint landlords"| n3
    n5 -->|"Yes"| n2
    n5 -->|"No"| n0
    classDef gap fill:#f3f2f1,stroke:#b1b4b6,stroke-dasharray: 5 5,color:#505a5f
    classDef decision fill:#fff7bf,stroke:#b58840
    classDef terminal fill:#cce2d8,stroke:#00703c
    classDef change stroke:#1d70b8,stroke-width:3px
    classDef journey fill:#d2e2f1,stroke:#1d70b8,stroke-width:2px
    classDef shared fill:#f3f2f1,stroke:#505a5f
    classDef startNode fill:#00703c,stroke:#00703c,color:#ffffff
    classDef entryPoint stroke:#00703c,stroke-width:4px
    class journeyStart startNode
    class n1 terminal
    class n4 decision
    class n4 entryPoint
    class n5 decision
```

## Pages

### Are you sure you want to deactivate this property?

`confirm` · ConfirmDeactivationStepConfig

[![v1](img/confirm/v1.thumb.jpg)](img/confirm/v1.jpg)

Shown on the default route


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown on the default route


### Check these actions before you deactivate 1, Example Road, EG1 1AA

`check-invitations` · CheckPendingInvitationsStepConfig

[![v1](img/check-invitations/v1.thumb.jpg)](img/check-invitations/v1.jpg)

Shown when Starting point: Property has a pending joint landlord invitation


### Deactivating a property when it has joint landlords

`cannot-deactivate` · CannotDeactivateStepConfig

[![v1](img/cannot-deactivate/v1.thumb.jpg)](img/cannot-deactivate/v1.jpg)

Shown when Starting point: Property has joint landlords

