# Update the governing body journey map

Generated 2026-12-07T16:59:39.616897100Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Gov body member address"]
        subgraph c2["Address"]
            n12["What is their contact address?"]
            n13["Select their contact address"]
            n14["What is their contact address?"]
            n16["No matching address in the UK found for ZZ9 9ZZ and Slate House"]
        end
        n11["Do they have a contact address in the UK?"]
        n15["What is their contact address?"]
    end
    subgraph c3["Changing answers"]
        n3["Who do you want to provide details for?"]
        n4["You’ve added 1 person"]
        n5["What is their full name?"]
        n6["What is their date of birth?"]
        n7["Do they have a contact address in the UK?"]
    end
    n0["You’ve added 2 people (3 variants)"]
    n1["Check your answers (4 variants)"]
    n2(["Local Organisation Landlord (4 variants)"])
    n8["Who do you want to provide details for?"]
    n9["What is their full name?"]
    n10["What is their date of birth?"]
    n17{"Remove gov body member"}
    n18{"Has any gov body members"}
    n19{"Initialise gov body members for gov body update"}
    journeyStart -->|"Add, change or remove members of your governing body"| n19
    journeyStart -->|"Add, change or remove members of your governing body"| n8
    n0 -->|"Continue"| n1
    n0 -->|"Add another person / Change Person 1 and 2 more"| n8
    n0 -->|"Remove Person 1 / Remove Person 2 / Remove Person 3"| n17
    n17 -->|"Some members"| n0
    n1 --> n2
    n0 -.->|"Add another person / Change Person 1 / Change Person 2"| n3
    n17 -.->|"Some members"| n4
    n3 -.->|"Director / Trustee and 2 more"| n5
    n5 -.->|"Continue"| n6
    n6 -.->|"Continue"| n7
    n8 --> n9
    n9 --> n10
    n10 --> n11
    n11 -->|"Yes"| n12
    n11 -->|"No"| n15
    n12 -->|"Find address"| n13
    n12 -->|"Postcode: ZZ9 9ZZ"| n16
    n13 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n0
    n13 -->|"I want to manually enter my address"| n14
    n13 -->|"Search again"| n12
    n14 --> n0
    n15 --> n0
    n16 -->|"Enter address manually"| n14
    n16 -->|"search again"| n12
    n17 -.->|"No members (not walked)"| n1
    n18 -->|"No members"| n8
    n18 -->|"Some members"| n0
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
    class n2 terminal
    class n3 change
    class n4 change
    class n5 change
    class n6 change
    class n7 change
    class n8 entryPoint
    class n17 decision
    class n18 decision
    class n19 decision
    class n19 entryPoint
```

## Pages

### You’ve added 2 people

`organisation-governing-body-member-list` · OrgGovBodyMemberListStepConfig

[![v1](img/organisation-governing-body-member-list/v1.thumb.jpg)](img/organisation-governing-body-member-list/v1.jpg)

Shown on the default route

[![v2](img/organisation-governing-body-member-list/v2.thumb.jpg)](img/organisation-governing-body-member-list/v2.jpg)

Shown when You’ve added 2 people: Add another person

[![v3](img/organisation-governing-body-member-list/v3.thumb.jpg)](img/organisation-governing-body-member-list/v3.jpg)

Shown when You’ve added 2 people: Remove Person 1


### Check your answers

`governing-body-check-your-answers` · UpdateGoverningBodyCyaStepConfig

[![v1](img/governing-body-check-your-answers/v1.thumb.jpg)](img/governing-body-check-your-answers/v1.jpg)

Shown on the default route

[![v2](img/governing-body-check-your-answers/v2.thumb.jpg)](img/governing-body-check-your-answers/v2.jpg)

Shown when You’ve added 2 people: Add another person

[![v3](img/governing-body-check-your-answers/v3.thumb.jpg)](img/governing-body-check-your-answers/v3.jpg)

Shown when You’ve added 2 people: Remove Person 1

[![v4](img/governing-body-check-your-answers/v4.thumb.jpg)](img/governing-body-check-your-answers/v4.jpg)

Shown when Starting point: Organisation has no governing body members


### Local Organisation Landlord

`/landlord/landlord-details`

[![v1](img/landlord_landlord-details/v1.thumb.jpg)](img/landlord_landlord-details/v1.jpg)

Shown on the default route

[![v2](img/landlord_landlord-details/v2.thumb.jpg)](img/landlord_landlord-details/v2.jpg)

Shown when You’ve added 2 people: Add another person

[![v3](img/landlord_landlord-details/v3.thumb.jpg)](img/landlord_landlord-details/v3.jpg)

Shown when You’ve added 2 people: Remove Person 1

[![v4](img/landlord_landlord-details/v4.thumb.jpg)](img/landlord_landlord-details/v4.jpg)

Shown when Starting point: Organisation has no governing body members


### Who do you want to provide details for?

`organisation-governing-body-who-to-provide` · OrgGovBodyWhoToProvideStepConfig

[![v1](img/change_organisation-governing-body-who-to-provide/v1.thumb.jpg)](img/change_organisation-governing-body-who-to-provide/v1.jpg)

Shown when Check your answers: Change; You’ve added 2 people: Add another person (when changing an answer)


### You’ve added 1 person

`organisation-governing-body-member-list` · OrgGovBodyMemberListStepConfig

[![v1](img/change_organisation-governing-body-member-list/v1.thumb.jpg)](img/change_organisation-governing-body-member-list/v1.jpg)

Shown when Check your answers: Change; You’ve added 2 people: Remove Person 1 (when changing an answer)


### What is their full name?

`organisation-governing-body-member-name` · OrgGovBodyMemberNameStepConfig

[![v1](img/change_organisation-governing-body-member-name/v1.thumb.jpg)](img/change_organisation-governing-body-member-name/v1.jpg)

Shown when Check your answers: Change; Who do you want to provide details for?: Director (when changing an answer)


### What is their date of birth?

`organisation-governing-body-member-dob` · OrgGovBodyMemberDobStepConfig

[![v1](img/change_organisation-governing-body-member-dob/v1.thumb.jpg)](img/change_organisation-governing-body-member-dob/v1.jpg)

Shown when Check your answers: Change (when changing an answer)


### Do they have a contact address in the UK?

`organisation-governing-body-member-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/change_organisation-governing-body-member-address_address-in-uk/v1.thumb.jpg)](img/change_organisation-governing-body-member-address_address-in-uk/v1.jpg)

Shown when Check your answers: Change (when changing an answer)


### Who do you want to provide details for?

`organisation-governing-body-who-to-provide` · OrgGovBodyWhoToProvideStepConfig

[![v1](img/organisation-governing-body-who-to-provide/v1.thumb.jpg)](img/organisation-governing-body-who-to-provide/v1.jpg)

Shown when You’ve added 2 people: Add another person


### What is their full name?

`organisation-governing-body-member-name` · OrgGovBodyMemberNameStepConfig

[![v1](img/organisation-governing-body-member-name/v1.thumb.jpg)](img/organisation-governing-body-member-name/v1.jpg)

Shown when You’ve added 2 people: Add another person


### What is their date of birth?

`organisation-governing-body-member-dob` · OrgGovBodyMemberDobStepConfig

[![v1](img/organisation-governing-body-member-dob/v1.thumb.jpg)](img/organisation-governing-body-member-dob/v1.jpg)

Shown when You’ve added 2 people: Add another person


### Do they have a contact address in the UK?

`organisation-governing-body-member-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/organisation-governing-body-member-address_address-in-uk/v1.thumb.jpg)](img/organisation-governing-body-member-address_address-in-uk/v1.jpg)

Shown when You’ve added 2 people: Add another person


### What is their contact address?

`organisation-governing-body-member-address/lookup-address` · LookupAddressStepConfig

[![v1](img/organisation-governing-body-member-address_lookup-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_lookup-address/v1.jpg)

Shown when You’ve added 2 people: Add another person


### Select their contact address

`organisation-governing-body-member-address/select-address` · SelectAddressStepConfig

[![v1](img/organisation-governing-body-member-address_select-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_select-address/v1.jpg)

Shown when You’ve added 2 people: Add another person


### What is their contact address?

`organisation-governing-body-member-address/manual-address` · ManualAddressStepConfig

[![v1](img/organisation-governing-body-member-address_manual-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_manual-address/v1.jpg)

Shown when You’ve added 2 people: Add another person


### What is their contact address?

`organisation-governing-body-member-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/organisation-governing-body-member-address_non-uk-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_non-uk-address/v1.jpg)

Shown when You’ve added 2 people: Add another person; Do they have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and Slate House

`organisation-governing-body-member-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/organisation-governing-body-member-address_no-address-found/v1.thumb.jpg)](img/organisation-governing-body-member-address_no-address-found/v1.jpg)

Shown when You’ve added 2 people: Add another person; What is their contact address?: Postcode: ZZ9 9ZZ

