# Update your address journey map

Generated 2026-12-07T16:56:33.238075600Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Address"]
        n1["What is your home address?"]
        n2["Select your home address"]
        n4["What is your home address?"]
        n6["No matching address in the UK found for ZZ9 9ZZ and Slate House"]
    end
    n0["Do you live in the UK?"]
    n3(["Alexander Smith"])
    n5["What is your home address?"]
    journeyStart -->|"Change Home address"| n0
    n0 -->|"Yes"| n1
    n0 -->|"No"| n5
    n1 -->|"Find address"| n2
    n1 -->|"Postcode: ZZ9 9ZZ"| n6
    n2 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n3
    n2 -->|"I want to manually enter my address"| n4
    n2 -->|"Search again"| n1
    n4 --> n3
    n5 --> n3
    n6 -->|"Enter address manually"| n4
    n6 -->|"search again"| n1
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

### Do you live in the UK?

`address-in-uk` · AddressInUkStepConfig

[![v1](img/address-in-uk/v1.thumb.jpg)](img/address-in-uk/v1.jpg)

Shown on the default route


### What is your home address?

`lookup-address` · LookupAddressStepConfig

[![v1](img/lookup-address/v1.thumb.jpg)](img/lookup-address/v1.jpg)

Shown on the default route


### Select your home address

`select-address` · SelectAddressStepConfig

[![v1](img/select-address/v1.thumb.jpg)](img/select-address/v1.jpg)

Shown on the default route


### Alexander Smith

`/landlord/landlord-details`

[![v1](img/landlord_landlord-details/v1.thumb.jpg)](img/landlord_landlord-details/v1.jpg)

Shown when Select your home address: Slate House, PRSDB Square, AA3 1AB


### What is your home address?

`manual-address` · ManualAddressStepConfig

[![v1](img/manual-address/v1.thumb.jpg)](img/manual-address/v1.jpg)

Shown on the default route


### What is your home address?

`non-uk-address` · ManualAddressStepConfig

[![v1](img/non-uk-address/v1.thumb.jpg)](img/non-uk-address/v1.jpg)

Shown when Do you live in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and Slate House

`no-address-found` · NoAddressFoundStepConfig

[![v1](img/no-address-found/v1.thumb.jpg)](img/no-address-found/v1.jpg)

Shown when What is your home address?: Postcode: ZZ9 9ZZ

