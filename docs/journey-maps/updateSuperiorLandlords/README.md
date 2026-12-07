# Update a property's superior landlords journey map

Generated 2026-12-07T16:56:15.178869700Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Superior landlords details"]
        subgraph c2["Superior landlord address"]
            subgraph c3["Address"]
                n11["What is Jane Smith’s contact address?"]
                n12["Select Jane Smith’s contact address"]
                n14["No matching address in the UK found for ZZ9 9ZZ and 1"]
                n15["What is Jane Smith’s contact address?"]
            end
            n10["Does Jane Smith have a contact address in the UK?"]
            n13["What is Jane Smith’s contact address?"]
        end
        n1["Can you provide the details of this person in the ownership chain?"]
        n2["What is this person’s name?"]
        n3["Which contact information can you provide for Jane Smith?"]
        n4["What is Jane Smith’s email address?"]
        n5["You’ve added 1 person in the ownership chain (7 variants)"]
        n7["Are you sure you want to remove Jane Smith? (3 variants)"]
        n16{"Has any superior landlords"}
    end
    n0["Other people in the ownership chain"]
    n6(["1 Example Road EG1 1AA England (2 variants)"])
    n8["Check your answers"]
    n9(["Sorry, there is a problem with the service"])
    n17{"Superior landlords back routing"}
    n18{"Superior landlords update routing"}
    n19{"Start superior landlords update"}
    journeyStart -->|"Change Is there anyone else in the property’s ownership chain?"| n19
    journeyStart -->|"Add, change or remove people in the ownership chain"| n5
    n0 -->|"Yes, add first person in the ownership chain"| n16
    n16 -->|"No members"| n1
    n0 -->|"No"| n8
    n1 -->|"Yes"| n2
    n1 -->|"No"| n5
    n2 --> n3
    n3 -->|"Email address"| n4
    n3 -->|"Postal address"| n10
    n4 --> n5
    n5 -->|"Confirm and submit update"| n17
    n17 -->|"Some members"| n6
    n5 -->|"Add another person in the ownership chain / Change"| n1
    n5 -->|"Remove"| n7
    n7 -->|"Yes"| n0
    n7 -->|"No / Cancel / Yes"| n5
    n8 -->|"Confirm and submit update"| n9
    n8 -->|"Change Is there anyone else in the property’s ownership chain?"| n0
    n10 -->|"Yes"| n11
    n10 -->|"No"| n13
    n11 -->|"Find address"| n12
    n11 -->|"Postcode: ZZ9 9ZZ"| n14
    n12 -->|"1 Fictional Road, FA1 1AA"| n5
    n12 -->|"I want to manually enter my address"| n15
    n12 -->|"Search again"| n11
    n17 -->|"Some members"| n9
    n13 --> n5
    n14 -->|"Enter address manually"| n15
    n14 -->|"search again"| n11
    n15 --> n5
    n7 -->|"No members"| n17
    n12 -.->|"Address already registered (not walked)"| n5
    n8 -->|"Complete"| n6
    n18 -->|"Has superior landlords"| n5
    n18 -->|"No superior landlords added"| n0
    n16 -.->|"Some members (not walked)"| n5
    n17 -->|"No members"| n0
    n19 -.-> n18
    classDef gap fill:#f3f2f1,stroke:#b1b4b6,stroke-dasharray: 5 5,color:#505a5f
    classDef decision fill:#fff7bf,stroke:#b58840
    classDef terminal fill:#cce2d8,stroke:#00703c
    classDef change stroke:#1d70b8,stroke-width:3px
    classDef journey fill:#d2e2f1,stroke:#1d70b8,stroke-width:2px
    classDef shared fill:#f3f2f1,stroke:#505a5f
    classDef startNode fill:#00703c,stroke:#00703c,color:#ffffff
    classDef entryPoint stroke:#00703c,stroke-width:4px
    class journeyStart startNode
    class n5 entryPoint
    class n6 terminal
    class n9 terminal
    class n16 decision
    class n17 decision
    class n18 decision
    class n19 decision
    class n19 entryPoint
```

## Pages

### Other people in the ownership chain

`anyone-in-ownership-chain` · AnyoneInOwnershipChainStepConfig

[![v1](img/anyone-in-ownership-chain/v1.thumb.jpg)](img/anyone-in-ownership-chain/v1.jpg)

Shown on the default route


### Can you provide the details of this person in the ownership chain?

`superior-landlord-provide-details` · ProvideSuperiorLandlordDetailsStepConfig

[![v1](img/superior-landlord-provide-details/v1.thumb.jpg)](img/superior-landlord-provide-details/v1.jpg)

Shown on the default route


### What is this person’s name?

`superior-landlord-name` · SuperiorLandlordNameStepConfig

[![v1](img/superior-landlord-name/v1.thumb.jpg)](img/superior-landlord-name/v1.jpg)

Shown on the default route


### Which contact information can you provide for Jane Smith?

`superior-landlord-contact-type` · SuperiorLandlordContactTypeStepConfig

[![v1](img/superior-landlord-contact-type/v1.thumb.jpg)](img/superior-landlord-contact-type/v1.jpg)

Shown on the default route


### What is Jane Smith’s email address?

`superior-landlord-email` · SuperiorLandlordEmailStepConfig

[![v1](img/superior-landlord-email/v1.thumb.jpg)](img/superior-landlord-email/v1.jpg)

Shown on the default route


### You’ve added 1 person in the ownership chain

`superior-landlords-list` · SuperiorLandlordsListStepConfig

[![v1](img/superior-landlords-list/v1.thumb.jpg)](img/superior-landlords-list/v1.jpg)

Shown on the default route

[![v2](img/superior-landlords-list/v2.thumb.jpg)](img/superior-landlords-list/v2.jpg)

Shown when Can you provide the details of this person in the ownership chain?: No

[![v3](img/superior-landlords-list/v3.thumb.jpg)](img/superior-landlords-list/v3.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address

[![v4](img/superior-landlords-list/v4.thumb.jpg)](img/superior-landlords-list/v4.jpg)

Shown when You’ve added 1 person in the ownership chain: Add another person in the ownership chain

[![v5](img/superior-landlords-list/v5.thumb.jpg)](img/superior-landlords-list/v5.jpg)

Shown when Starting point: Property has a superior landlord

[![v6](img/superior-landlords-list/v6.thumb.jpg)](img/superior-landlords-list/v6.jpg)

Shown when Starting point: Property has a superior landlord; You’ve added 1 person in the ownership chain: Add another person in the ownership chain

[![v7](img/superior-landlords-list/v7.thumb.jpg)](img/superior-landlords-list/v7.jpg)

Shown when Starting point: Property has a superior landlord; You’ve added 1 person in the ownership chain: Add another person in the ownership chain; You’ve added 2 people in the ownership chain: Change


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown when You’ve added 1 person in the ownership chain: Confirm and submit update

[![v2](img/landlord_property-details_1/v2.thumb.jpg)](img/landlord_property-details_1/v2.jpg)

Shown when Starting point: Property has a superior landlord; You’ve added 1 person in the ownership chain: Confirm and submit update


### Are you sure you want to remove Jane Smith?

`remove-superior-landlord` · ConfirmRemoveSuperiorLandlordStepConfig

[![v1](img/remove-superior-landlord/v1.thumb.jpg)](img/remove-superior-landlord/v1.jpg)

Shown on the default route

[![v2](img/remove-superior-landlord/v2.thumb.jpg)](img/remove-superior-landlord/v2.jpg)

Shown when Can you provide the details of this person in the ownership chain?: No

[![v3](img/remove-superior-landlord/v3.thumb.jpg)](img/remove-superior-landlord/v3.jpg)

Shown when Starting point: Property has a superior landlord


### Check your answers

`check-your-answers` · UpdateSuperiorLandlordsCheckYourAnswersStepConfig

[![v1](img/check-your-answers/v1.thumb.jpg)](img/check-your-answers/v1.jpg)

Shown when Other people in the ownership chain: No


### Sorry, there is a problem with the service

`/error/update-conflict-error`

[![v1](img/error_update-conflict-error/v1.thumb.jpg)](img/error_update-conflict-error/v1.jpg)

Shown when Other people in the ownership chain: No; Check your answers: Confirm and submit update


### Does Jane Smith have a contact address in the UK?

`superior-landlord-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/superior-landlord-address_address-in-uk/v1.thumb.jpg)](img/superior-landlord-address_address-in-uk/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`superior-landlord-address/lookup-address` · LookupAddressStepConfig

[![v1](img/superior-landlord-address_lookup-address/v1.thumb.jpg)](img/superior-landlord-address_lookup-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### Select Jane Smith’s contact address

`superior-landlord-address/select-address` · SelectAddressStepConfig

[![v1](img/superior-landlord-address_select-address/v1.thumb.jpg)](img/superior-landlord-address_select-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`superior-landlord-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/superior-landlord-address_non-uk-address/v1.thumb.jpg)](img/superior-landlord-address_non-uk-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address; Does Jane Smith have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`superior-landlord-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/superior-landlord-address_no-address-found/v1.thumb.jpg)](img/superior-landlord-address_no-address-found/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### What is Jane Smith’s contact address?

`superior-landlord-address/manual-address` · ManualAddressStepConfig

[![v1](img/superior-landlord-address_manual-address/v1.thumb.jpg)](img/superior-landlord-address_manual-address/v1.jpg)

Shown when Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ

