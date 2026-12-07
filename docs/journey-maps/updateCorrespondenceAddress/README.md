# Update the correspondence address journey map

Generated 2026-12-07T16:47:44.033869800Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Changing answers"]
        n4["Enter a postal address"]
    end
    n0["Where the council should send post about this property"]
    n1["Select a postal address"]
    n2["Check your answers"]
    n3(["1 Example Road EG1 1AA England"])
    n5["No matching address in England or Wales found for ZZ9 9ZZ and Slate House"]
    n6["Enter a postal address"]
    journeyStart -->|"Change Contact address"| n0
    n0 -->|"Find address"| n1
    n0 -->|"Postcode: ZZ9 9ZZ"| n5
    n1 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n2
    n1 -->|"I want to manually enter my address"| n6
    n1 -->|"Search again"| n0
    n2 --> n3
    n1 -.->|"I want to manually enter my address"| n4
    n4 -.->|"Confirm and continue"| n2
    n5 -->|"Enter address manually"| n6
    n5 -->|"search again"| n0
    n6 --> n2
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

### Where the council should send post about this property

`lookup-address` · LookupAddressStepConfig

[![v1](img/lookup-address/v1.thumb.jpg)](img/lookup-address/v1.jpg)

Shown on the default route


### Select a postal address

`select-address` · SelectAddressStepConfig

[![v1](img/select-address/v1.thumb.jpg)](img/select-address/v1.jpg)

Shown on the default route


### Check your answers

`correspondence-address-check-your-answers` · UpdateCorrespondenceAddressCyaConfig

[![v1](img/correspondence-address-check-your-answers/v1.thumb.jpg)](img/correspondence-address-check-your-answers/v1.jpg)

Shown on the default route


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown on the default route


### Enter a postal address

`manual-address` · ManualAddressStepConfig

[![v1](img/change_manual-address/v1.thumb.jpg)](img/change_manual-address/v1.jpg)

Shown when Check your answers: Change Postal address; Select a postal address: I want to manually enter my address (when changing an answer)


### No matching address in England or Wales found for ZZ9 9ZZ and Slate House

`no-address-found` · NoAddressFoundStepConfig

[![v1](img/no-address-found/v1.thumb.jpg)](img/no-address-found/v1.jpg)

Shown when Where the council should send post about this property: Postcode: ZZ9 9ZZ


### Enter a postal address

`manual-address` · ManualAddressStepConfig

[![v1](img/manual-address/v1.thumb.jpg)](img/manual-address/v1.jpg)

Shown when Where the council should send post about this property: Postcode: ZZ9 9ZZ

