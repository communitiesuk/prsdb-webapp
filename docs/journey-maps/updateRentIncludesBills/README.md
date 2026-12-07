# Update whether rent includes bills journey map

Generated 2026-12-07T16:51:32.785477Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    n0["Does the rent include any bills?"]
    n1["Which bills are included?"]
    n2["Check your answers (2 variants)"]
    n3(["1 Example Road EG1 1AA England (2 variants)"])
    journeyStart -->|"Change Rent includes bills"| n0
    n0 -->|"Yes"| n1
    n0 -->|"No"| n2
    n1 --> n2
    n2 --> n3
    classDef gap fill:#f3f2f1,stroke:#b1b4b6,stroke-dasharray: 5 5,color:#505a5f
    classDef decision fill:#fff7bf,stroke:#b58840
    classDef terminal fill:#cce2d8,stroke:#00703c
    classDef change stroke:#1d70b8,stroke-width:3px
    classDef journey fill:#d2e2f1,stroke:#1d70b8,stroke-width:2px
    classDef shared fill:#f3f2f1,stroke:#505a5f
    classDef startNode fill:#00703c,stroke:#00703c,color:#ffffff
    classDef entryPoint stroke:#00703c,stroke-width:4px
    class journeyStart startNode
    class n0 entryPoint
    class n3 terminal
```

## Pages

### Does the rent include any bills?

`rent-includes-bills` · RentIncludesBillsStepConfig

[![v1](img/rent-includes-bills/v1.thumb.jpg)](img/rent-includes-bills/v1.jpg)

Shown on the default route


### Which bills are included?

`bills-included` · BillsIncludedStepConfig

[![v1](img/bills-included/v1.thumb.jpg)](img/bills-included/v1.jpg)

Shown on the default route


### Check your answers

`rent-includes-bills-check-your-answers` · UpdateRentIncludesBillsCyaConfig

[![v1](img/rent-includes-bills-check-your-answers/v1.thumb.jpg)](img/rent-includes-bills-check-your-answers/v1.jpg)

Shown on the default route

[![v2](img/rent-includes-bills-check-your-answers/v2.thumb.jpg)](img/rent-includes-bills-check-your-answers/v2.jpg)

Shown when Does the rent include any bills?: No


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown on the default route

[![v2](img/landlord_property-details_1/v2.thumb.jpg)](img/landlord_property-details_1/v2.jpg)

Shown when Does the rent include any bills?: No

