# Update the lead trustee journey map

Generated 2026-12-07T16:58:57.019568500Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Trustee address"]
        subgraph c2["Address"]
            n5["What is the lead trustee’s contact address?"]
            n6["Select the lead trustee’s contact address"]
            n12["No matching address in the UK found for ZZ9 9ZZ and Slate House"]
            n13["What is the lead trustee’s contact address?"]
        end
        n4["Does the lead trustee have a contact address in the UK?"]
        n11["What is the lead trustee’s contact address?"]
    end
    subgraph c3["Changing answers"]
        n9["What is the lead trustee’s contact address?"]
        n10["What is the lead trustee’s contact address?"]
    end
    n0["What is the lead trustee’s full name?"]
    n1["What is the lead trustee’s date of birth?"]
    n2["What is the lead trustee’s email address?"]
    n3["What is the lead trustee’s phone number?"]
    n7["Check your answers"]
    n8(["Local Organisation Landlord"])
    journeyStart -->|"Change"| n0
    n0 --> n1
    n1 --> n2
    n2 --> n3
    n3 --> n4
    n4 -->|"Yes"| n5
    n4 -->|"No"| n11
    n5 -->|"Find address"| n6
    n5 -->|"Postcode: ZZ9 9ZZ"| n12
    n6 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n7
    n6 -->|"I want to manually enter my address"| n13
    n6 -->|"Search again"| n5
    n7 --> n8
    n4 -.->|"No"| n9
    n9 -.->|"Continue"| n7
    n6 -.->|"I want to manually enter my address"| n10
    n10 -.->|"Continue"| n7
    n11 --> n7
    n12 -->|"Enter address manually"| n13
    n12 -->|"search again"| n5
    n13 --> n7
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
    class n8 terminal
    class n9 change
    class n10 change
```

## Pages

### What is the lead trustee’s full name?

`lead-trustee-name` · LeadTrusteeNameStepConfig

[![v1](img/lead-trustee-name/v1.thumb.jpg)](img/lead-trustee-name/v1.jpg)

Shown on the default route


### What is the lead trustee’s date of birth?

`lead-trustee-dob` · LeadTrusteeDobStepConfig

[![v1](img/lead-trustee-dob/v1.thumb.jpg)](img/lead-trustee-dob/v1.jpg)

Shown on the default route


### What is the lead trustee’s email address?

`lead-trustee-email` · LeadTrusteeEmailStepConfig

[![v1](img/lead-trustee-email/v1.thumb.jpg)](img/lead-trustee-email/v1.jpg)

Shown on the default route


### What is the lead trustee’s phone number?

`lead-trustee-phone` · LeadTrusteePhoneStepConfig

[![v1](img/lead-trustee-phone/v1.thumb.jpg)](img/lead-trustee-phone/v1.jpg)

Shown on the default route


### Does the lead trustee have a contact address in the UK?

`lead-trustee-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/lead-trustee-address_address-in-uk/v1.thumb.jpg)](img/lead-trustee-address_address-in-uk/v1.jpg)

Shown on the default route


### What is the lead trustee’s contact address?

`lead-trustee-address/lookup-address` · LookupAddressStepConfig

[![v1](img/lead-trustee-address_lookup-address/v1.thumb.jpg)](img/lead-trustee-address_lookup-address/v1.jpg)

Shown on the default route


### Select the lead trustee’s contact address

`lead-trustee-address/select-address` · SelectAddressStepConfig

[![v1](img/lead-trustee-address_select-address/v1.thumb.jpg)](img/lead-trustee-address_select-address/v1.jpg)

Shown on the default route


### Check your answers

`lead-trustee-check-your-answers` · UpdateLeadTrusteeCyaStepConfig

[![v1](img/lead-trustee-check-your-answers/v1.thumb.jpg)](img/lead-trustee-check-your-answers/v1.jpg)

Shown on the default route


### Local Organisation Landlord

`/landlord/landlord-details`

[![v1](img/landlord_landlord-details/v1.thumb.jpg)](img/landlord_landlord-details/v1.jpg)

Shown on the default route


### What is the lead trustee’s contact address?

`lead-trustee-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/change_lead-trustee-address_non-uk-address/v1.thumb.jpg)](img/change_lead-trustee-address_non-uk-address/v1.jpg)

Shown when Check your answers: Change Address; Does the lead trustee have a contact address in the UK?: No (when changing an answer)


### What is the lead trustee’s contact address?

`lead-trustee-address/manual-address` · ManualAddressStepConfig

[![v1](img/change_lead-trustee-address_manual-address/v1.thumb.jpg)](img/change_lead-trustee-address_manual-address/v1.jpg)

Shown when Check your answers: Change Address; Select the lead trustee’s contact address: I want to manually enter my address (when changing an answer)


### What is the lead trustee’s contact address?

`lead-trustee-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/lead-trustee-address_non-uk-address/v1.thumb.jpg)](img/lead-trustee-address_non-uk-address/v1.jpg)

Shown when Does the lead trustee have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and Slate House

`lead-trustee-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/lead-trustee-address_no-address-found/v1.thumb.jpg)](img/lead-trustee-address_no-address-found/v1.jpg)

Shown when What is the lead trustee’s contact address?: Postcode: ZZ9 9ZZ


### What is the lead trustee’s contact address?

`lead-trustee-address/manual-address` · ManualAddressStepConfig

[![v1](img/lead-trustee-address_manual-address/v1.thumb.jpg)](img/lead-trustee-address_manual-address/v1.jpg)

Shown when What is the lead trustee’s contact address?: Postcode: ZZ9 9ZZ

