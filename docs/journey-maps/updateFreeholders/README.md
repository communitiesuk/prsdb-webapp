# Update a property's freeholders journey map

Generated 2026-12-07T16:52:51.251143200Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Freeholder address"]
        subgraph c2["Address"]
            n9["What is Jane Smith’s contact address?"]
            n10["Select Jane Smith’s contact address"]
            n11["What is Jane Smith’s contact address?"]
            n13["No matching address in the UK found for ZZ9 9ZZ and 1"]
        end
        n8["Does Jane Smith have a contact address in the UK?"]
        n12["What is Jane Smith’s contact address?"]
    end
    n0["You’ve added 1 freeholder (6 variants)"]
    n1(["1 Example Road EG1 1AA England"])
    n2["Can you provide this freeholder’s details?"]
    n3["What is this freeholder’s name?"]
    n4["Which contact information can you provide for Jane Smith?"]
    n5["What is Jane Smith’s email address?"]
    n6(["Sorry, there is a problem with the service"])
    n7["Are you sure you want to remove this unknown freeholder? (2 variants)"]
    n14{"Has any freeholders"}
    n15{"Initialise freeholders update"}
    journeyStart -->|"Add, change or remove freeholders"| n15
    n0 -->|"Confirm and submit update"| n1
    n0 -->|"Add another freeholder / Change"| n2
    n2 -->|"Yes"| n3
    n2 -->|"No"| n0
    n3 --> n4
    n4 -->|"Email address"| n5
    n4 -->|"Postal address"| n8
    n5 --> n0
    n0 -->|"Remove"| n7
    n0 -->|"Confirm and submit update"| n6
    n7 --> n0
    n8 -->|"Yes"| n9
    n8 -->|"No"| n12
    n9 -->|"Find address"| n10
    n9 -->|"Postcode: ZZ9 9ZZ"| n13
    n10 -->|"1 Fictional Road, FA1 1AA"| n0
    n10 -->|"I want to manually enter my address"| n11
    n10 -->|"Search again"| n9
    n11 --> n0
    n12 --> n0
    n13 -->|"Enter address manually"| n11
    n13 -->|"search again"| n9
    n7 -.->|"No members (not walked)"| n1
    n10 -.->|"Address already registered (not walked)"| n0
    n14 -.->|"No members (not walked)"| n2
    n14 -->|"Some members"| n0
    n15 -.-> n14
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
    class n6 terminal
    class n14 decision
    class n15 decision
    class n15 entryPoint
```

## Pages

### You’ve added 1 freeholder

`freeholders-list` · FreeholdersListStepConfig

[![v1](img/freeholders-list/v1.thumb.jpg)](img/freeholders-list/v1.jpg)

Shown on the default route

[![v2](img/freeholders-list/v2.thumb.jpg)](img/freeholders-list/v2.jpg)

Shown on the default route

[![v3](img/freeholders-list/v3.thumb.jpg)](img/freeholders-list/v3.jpg)

Shown when You’ve added 1 freeholder: Change

[![v4](img/freeholders-list/v4.thumb.jpg)](img/freeholders-list/v4.jpg)

Shown when Can you provide this freeholder’s details?: No

[![v5](img/freeholders-list/v5.thumb.jpg)](img/freeholders-list/v5.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address

[![v6](img/freeholders-list/v6.thumb.jpg)](img/freeholders-list/v6.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown when You’ve added 1 freeholder: Confirm and submit update


### Can you provide this freeholder’s details?

`freeholder-provide-details` · ProvideFreeholderDetailsStepConfig

[![v1](img/freeholder-provide-details/v1.thumb.jpg)](img/freeholder-provide-details/v1.jpg)

Shown on the default route


### What is this freeholder’s name?

`freeholder-name` · FreeholderNameStepConfig

[![v1](img/freeholder-name/v1.thumb.jpg)](img/freeholder-name/v1.jpg)

Shown on the default route


### Which contact information can you provide for Jane Smith?

`freeholder-contact-type` · FreeholderContactTypeStepConfig

[![v1](img/freeholder-contact-type/v1.thumb.jpg)](img/freeholder-contact-type/v1.jpg)

Shown on the default route


### What is Jane Smith’s email address?

`freeholder-email` · FreeholderEmailStepConfig

[![v1](img/freeholder-email/v1.thumb.jpg)](img/freeholder-email/v1.jpg)

Shown on the default route


### Sorry, there is a problem with the service

`/error/update-conflict-error`

[![v1](img/error_update-conflict-error/v1.thumb.jpg)](img/error_update-conflict-error/v1.jpg)

Shown when You’ve added 2 freeholders: Confirm and submit update


### Are you sure you want to remove this unknown freeholder?

`remove-freeholder` · ConfirmRemoveFreeholderStepConfig

[![v1](img/remove-freeholder/v1.thumb.jpg)](img/remove-freeholder/v1.jpg)

Shown on the default route

[![v2](img/remove-freeholder/v2.thumb.jpg)](img/remove-freeholder/v2.jpg)

Shown when You’ve added 2 freeholders: Remove


### Does Jane Smith have a contact address in the UK?

`freeholder-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/freeholder-address_address-in-uk/v1.thumb.jpg)](img/freeholder-address_address-in-uk/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`freeholder-address/lookup-address` · LookupAddressStepConfig

[![v1](img/freeholder-address_lookup-address/v1.thumb.jpg)](img/freeholder-address_lookup-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### Select Jane Smith’s contact address

`freeholder-address/select-address` · SelectAddressStepConfig

[![v1](img/freeholder-address_select-address/v1.thumb.jpg)](img/freeholder-address_select-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`freeholder-address/manual-address` · ManualAddressStepConfig

[![v1](img/freeholder-address_manual-address/v1.thumb.jpg)](img/freeholder-address_manual-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`freeholder-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/freeholder-address_non-uk-address/v1.thumb.jpg)](img/freeholder-address_non-uk-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address; Does Jane Smith have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`freeholder-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/freeholder-address_no-address-found/v1.thumb.jpg)](img/freeholder-address_no-address-found/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ

