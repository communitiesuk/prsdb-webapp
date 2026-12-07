# Update the rent frequency and amount journey map

Generated 2026-12-07T16:51:19.407514800Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Changing answers"]
        n4["Rent charged every 4 weeks (3 variants)"]
    end
    n0["How often do you charge rent?"]
    n1["Rent charged each month (4 variants)"]
    n2["Check your answers"]
    n3(["1 Example Road EG1 1AA England"])
    journeyStart -->|"Change When rent is paid"| n0
    n0 --> n1
    n1 --> n2
    n2 --> n3
    n0 -.->|"Every 4 weeks / Weekly / Other"| n4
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
    class n4 change
```

## Pages

### How often do you charge rent?

`rent-frequency` · RentFrequencyStepConfig

[![v1](img/rent-frequency/v1.thumb.jpg)](img/rent-frequency/v1.jpg)

Shown on the default route


### Rent charged each month

`rent-amount` · RentAmountStepConfig

[![v1](img/rent-amount/v1.thumb.jpg)](img/rent-amount/v1.jpg)

Shown on the default route

[![v2](img/rent-amount/v2.thumb.jpg)](img/rent-amount/v2.jpg)

Shown when How often do you charge rent?: Every 4 weeks

[![v3](img/rent-amount/v3.thumb.jpg)](img/rent-amount/v3.jpg)

Shown when How often do you charge rent?: Weekly

[![v4](img/rent-amount/v4.thumb.jpg)](img/rent-amount/v4.jpg)

Shown when How often do you charge rent?: Other


### Check your answers

`rent-frequency-and-amount-check-your-answers` · UpdateRentFrequencyAndAmountCyaConfig

[![v1](img/rent-frequency-and-amount-check-your-answers/v1.thumb.jpg)](img/rent-frequency-and-amount-check-your-answers/v1.jpg)

Shown on the default route


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown on the default route


### Rent charged every 4 weeks

`rent-amount` · RentAmountStepConfig

[![v1](img/change_rent-amount/v1.thumb.jpg)](img/change_rent-amount/v1.jpg)

Shown when Check your answers: Change When rent is paid; How often do you charge rent?: Every 4 weeks (when changing an answer)

[![v2](img/change_rent-amount/v2.thumb.jpg)](img/change_rent-amount/v2.jpg)

Shown when Check your answers: Change When rent is paid; How often do you charge rent?: Weekly (when changing an answer)

[![v3](img/change_rent-amount/v3.thumb.jpg)](img/change_rent-amount/v3.jpg)

Shown when Check your answers: Change When rent is paid; How often do you charge rent?: Other (when changing an answer)

