# Update a property's ownership journey map

Generated 2026-12-07T16:55:21.322812900Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c1["Ownership type"]
        n0["Do you own this property?"]
        n1["What kind of ownership do you have?"]
        n2["Which type of freehold do you have?"]
    end
    subgraph c2["Freeholders"]
        subgraph c3["Freeholders details"]
            subgraph c4["Freeholder address"]
                subgraph c5["Address"]
                    n27["What is Jane Smith’s contact address?"]
                    n28["Select Jane Smith’s contact address"]
                    n31["What is Jane Smith’s contact address?"]
                    n32["Select Jane Smith’s contact address"]
                    n33["What is Jane Smith’s contact address?"]
                    n35["No matching address in the UK found for ZZ9 9ZZ and 1"]
                    n36["What is Jane Smith’s contact address?"]
                    n38["No matching address in the UK found for ZZ9 9ZZ and 1"]
                end
                n30["Does Jane Smith have a contact address in the UK?"]
                n37["What is Jane Smith’s contact address?"]
            end
            n13["You’ve added 1 freeholder (9 variants)"]
            n21["Can you provide this freeholder’s details?"]
            n22["What is this freeholder’s name?"]
            n23["Which contact information can you provide for Jane Smith?"]
            n24["What is Jane Smith’s email address?"]
            n25["Are you sure you want to remove this unknown freeholder? (2 variants)"]
            n40{"Has any freeholders"}
        end
        n12["Add freeholders (2 variants)"]
        n41{"Freeholders back routing"}
    end
    subgraph c6["Superior landlords"]
        subgraph c7["Superior landlords details"]
            subgraph c8["Superior landlord address"]
                n26["Does Jane Smith have a contact address in the UK?"]
                n34["What is Jane Smith’s contact address?"]
            end
            n15["Can you provide the details of this person in the ownership chain?"]
            n16["What is this person’s name?"]
            n17["Which contact information can you provide for Jane Smith?"]
            n18["What is Jane Smith’s email address?"]
            n19["You’ve added 1 person in the ownership chain (8 variants)"]
            n29["Are you sure you want to remove Jane Smith? (3 variants)"]
            n42{"Has any superior landlords"}
        end
        n14["Other people in the ownership chain"]
        n43{"Superior landlords back routing"}
    end
    subgraph c9["Changing answers"]
        n5["Add freeholders (2 variants)"]
        n6["You’ve added 1 freeholder (2 variants)"]
        n7["Other people in the ownership chain"]
        n8["Can you provide this freeholder’s details?"]
        n9["Are you sure you want to remove this unknown freeholder?"]
        n10["Can you provide the details of this person in the ownership chain?"]
        n11["What is this freeholder’s name?"]
    end
    n3["Check your answers (12 variants)"]
    n4(["1 Example Road EG1 1AA England (11 variants)"])
    n20(["Sorry, there is a problem with the service"])
    n39{"Ownership structure routing"}
    journeyStart -->|"Change Do you own this property?"| n0
    n0 -->|"Yes"| n1
    n0 -->|"No"| n39
    n39 -->|"Ask freeholders and superior landlords / Ask freeholders"| n12
    n1 -->|"Freehold / Freehold, Leasehold"| n2
    n1 -->|"Leasehold"| n39
    n2 --> n39
    n39 -->|"Skip all"| n3
    n3 -->|"Confirm and submit update"| n4
    n39 -.->|"Ask freeholders and superior landlords / Ask freeholders"| n5
    n5 -.->|"Add first freeholder"| n40
    n40 -.->|"Some members"| n6
    n6 -.->|"Continue"| n41
    n41 -.->|"Some members"| n7
    n6 -.->|"Add another freeholder / Change"| n8
    n6 -.->|"Remove"| n9
    n7 -.->|"Yes, add first person in the ownership chain"| n42
    n42 -.->|"No members"| n10
    n7 -.->|"No"| n3
    n8 -.->|"Yes"| n11
    n8 -.->|"No"| n6
    n9 -.->|"Yes"| n5
    n9 -.->|"No / Cancel"| n6
    n12 --> n40
    n40 -->|"Some members"| n13
    n13 -->|"Continue"| n41
    n41 -->|"Some members"| n14
    n13 -->|"Add another freeholder / Change"| n21
    n13 -->|"Remove"| n25
    n14 -->|"Yes, add first person in the ownership chain"| n42
    n42 -->|"No members"| n15
    n14 -->|"No"| n3
    n15 -->|"Yes"| n16
    n15 -->|"No"| n19
    n16 --> n17
    n17 -->|"Email address"| n18
    n17 -->|"Postal address"| n26
    n18 --> n19
    n19 -->|"Continue"| n43
    n43 -->|"Some members"| n3
    n19 -->|"Add another person in the ownership chain / Change"| n15
    n19 -->|"Remove"| n29
    n3 -->|"Confirm and submit update"| n20
    n39 -->|"Ask superior landlords"| n14
    n41 -->|"Some members"| n3
    n21 -->|"Yes"| n22
    n21 -->|"No"| n13
    n22 --> n23
    n23 -->|"Email address"| n24
    n23 -->|"Postal address"| n30
    n24 --> n13
    n25 -->|"Yes"| n12
    n25 -->|"No / Cancel / Yes"| n13
    n26 -->|"Yes"| n27
    n26 -->|"No"| n34
    n27 -->|"Find address"| n28
    n27 -->|"Postcode: ZZ9 9ZZ"| n35
    n28 -->|"1 Fictional Road, FA1 1AA"| n19
    n28 -->|"I want to manually enter my address"| n36
    n28 -->|"Search again"| n27
    n29 -->|"Yes"| n14
    n29 -->|"No / Cancel / Yes"| n19
    n30 -->|"Yes"| n31
    n30 -->|"No"| n37
    n31 -->|"Find address"| n32
    n31 -->|"Postcode: ZZ9 9ZZ"| n38
    n32 -->|"1 Fictional Road, FA1 1AA"| n13
    n32 -->|"I want to manually enter my address"| n33
    n32 -->|"Search again"| n31
    n33 --> n13
    n34 --> n19
    n35 -->|"Enter address manually"| n36
    n35 -->|"search again"| n27
    n36 --> n19
    n37 --> n13
    n38 -->|"Enter address manually"| n33
    n38 -->|"search again"| n31
    n40 -->|"No members"| n21
    n42 -->|"Some members"| n19
    n25 -->|"No members"| n41
    n32 -.->|"Address already registered (not walked)"| n13
    n29 -->|"No members"| n43
    n28 -.->|"Address already registered (not walked)"| n19
    n41 -->|"No members"| n12
    n43 -->|"No members"| n14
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
    class n4 terminal
    class n5 change
    class n6 change
    class n7 change
    class n8 change
    class n9 change
    class n10 change
    class n11 change
    class n20 terminal
    class n39 decision
    class n40 decision
    class n41 decision
    class n42 decision
    class n43 decision
```

## Pages

### Do you own this property?

`owns-property` · OwnsPropertyStepConfig

[![v1](img/owns-property/v1.thumb.jpg)](img/owns-property/v1.jpg)

Shown on the default route


### What kind of ownership do you have?

`ownership-kind` · OwnershipKindStepConfig

[![v1](img/ownership-kind/v1.thumb.jpg)](img/ownership-kind/v1.jpg)

Shown on the default route


### Which type of freehold do you have?

`freehold-type` · FreeholdTypeStepConfig

[![v1](img/freehold-type/v1.thumb.jpg)](img/freehold-type/v1.jpg)

Shown on the default route


### Check your answers

`check-your-answers` · UpdateOwnershipCheckYourAnswersStepConfig

[![v1](img/check-your-answers/v1.thumb.jpg)](img/check-your-answers/v1.jpg)

Shown on the default route

[![v2](img/check-your-answers/v2.thumb.jpg)](img/check-your-answers/v2.jpg)

Shown when Do you own this property?: No

[![v3](img/check-your-answers/v3.thumb.jpg)](img/check-your-answers/v3.jpg)

Shown when What kind of ownership do you have?: Leasehold

[![v4](img/check-your-answers/v4.thumb.jpg)](img/check-your-answers/v4.jpg)

Shown when What kind of ownership do you have?: Freehold, Leasehold

[![v5](img/check-your-answers/v5.thumb.jpg)](img/check-your-answers/v5.jpg)

Shown when Which type of freehold do you have?: Joint tenants

[![v6](img/check-your-answers/v6.thumb.jpg)](img/check-your-answers/v6.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder

[![v7](img/check-your-answers/v7.thumb.jpg)](img/check-your-answers/v7.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Change

[![v8](img/check-your-answers/v8.thumb.jpg)](img/check-your-answers/v8.jpg)

Shown when Do you own this property?: No; Other people in the ownership chain: No

[![v9](img/check-your-answers/v9.thumb.jpg)](img/check-your-answers/v9.jpg)

Shown when Do you own this property?: No; Can you provide the details of this person in the ownership chain?: No

[![v10](img/check-your-answers/v10.thumb.jpg)](img/check-your-answers/v10.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address

[![v11](img/check-your-answers/v11.thumb.jpg)](img/check-your-answers/v11.jpg)

Shown when Do you own this property?: No; You’ve added 1 person in the ownership chain: Add another person in the ownership chain

[![v12](img/check-your-answers/v12.thumb.jpg)](img/check-your-answers/v12.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Can you provide this freeholder’s details?: No


### 1 Example Road EG1 1AA England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown on the default route

[![v2](img/landlord_property-details_1/v2.thumb.jpg)](img/landlord_property-details_1/v2.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No

[![v3](img/landlord_property-details_1/v3.thumb.jpg)](img/landlord_property-details_1/v3.jpg)

Shown when Starting point: Property is a sole freehold; What kind of ownership do you have?: Leasehold

[![v4](img/landlord_property-details_1/v4.thumb.jpg)](img/landlord_property-details_1/v4.jpg)

Shown when Starting point: Property is a sole freehold; What kind of ownership do you have?: Freehold, Leasehold

[![v5](img/landlord_property-details_1/v5.thumb.jpg)](img/landlord_property-details_1/v5.jpg)

Shown when Starting point: Property is a sole freehold; Which type of freehold do you have?: Joint tenants

[![v6](img/landlord_property-details_1/v6.thumb.jpg)](img/landlord_property-details_1/v6.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; Can you provide this freeholder’s details?: No

[![v7](img/landlord_property-details_1/v7.thumb.jpg)](img/landlord_property-details_1/v7.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address

[![v8](img/landlord_property-details_1/v8.thumb.jpg)](img/landlord_property-details_1/v8.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder

[![v9](img/landlord_property-details_1/v9.thumb.jpg)](img/landlord_property-details_1/v9.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; Other people in the ownership chain: No

[![v10](img/landlord_property-details_1/v10.thumb.jpg)](img/landlord_property-details_1/v10.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; Can you provide the details of this person in the ownership chain?: No

[![v11](img/landlord_property-details_1/v11.thumb.jpg)](img/landlord_property-details_1/v11.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### Add freeholders

`freeholders` · FreeholdersInfoStepConfig

[![v1](img/change_freeholders/v1.thumb.jpg)](img/change_freeholders/v1.jpg)

Shown when Check your answers: Change Do you own this property?; Do you own this property?: No (when changing an answer)

[![v2](img/change_freeholders/v2.thumb.jpg)](img/change_freeholders/v2.jpg)

Shown when Check your answers: Change Do you own this property?; Which type of freehold do you have?: Joint tenants (when changing an answer)


### You’ve added 1 freeholder

`freeholders-list` · FreeholdersListStepConfig

[![v1](img/change_freeholders-list/v1.thumb.jpg)](img/change_freeholders-list/v1.jpg)

Shown when Check your answers: Change Do you own this property? (when changing an answer)

[![v2](img/change_freeholders-list/v2.thumb.jpg)](img/change_freeholders-list/v2.jpg)

Shown when Check your answers: Change Do you own this property?; Can you provide this freeholder’s details?: No (when changing an answer)


### Other people in the ownership chain

`anyone-in-ownership-chain` · AnyoneInOwnershipChainStepConfig

[![v1](img/change_anyone-in-ownership-chain/v1.thumb.jpg)](img/change_anyone-in-ownership-chain/v1.jpg)

Shown when Check your answers: Change Do you own this property?; You’ve added 1 freeholder: Continue (when changing an answer)


### Can you provide this freeholder’s details?

`freeholder-provide-details` · ProvideFreeholderDetailsStepConfig

[![v1](img/change_freeholder-provide-details/v1.thumb.jpg)](img/change_freeholder-provide-details/v1.jpg)

Shown when Check your answers: Change Do you own this property?; You’ve added 1 freeholder: Add another freeholder (when changing an answer)


### Are you sure you want to remove this unknown freeholder?

`remove-freeholder` · ConfirmRemoveFreeholderStepConfig

[![v1](img/change_remove-freeholder/v1.thumb.jpg)](img/change_remove-freeholder/v1.jpg)

Shown when Check your answers: Change Do you own this property?; You’ve added 1 freeholder: Remove (when changing an answer)


### Can you provide the details of this person in the ownership chain?

`superior-landlord-provide-details` · ProvideSuperiorLandlordDetailsStepConfig

[![v1](img/change_superior-landlord-provide-details/v1.thumb.jpg)](img/change_superior-landlord-provide-details/v1.jpg)

Shown when Check your answers: Change Do you own this property?; Other people in the ownership chain: Yes, add first person in the ownership chain (when changing an answer)


### What is this freeholder’s name?

`freeholder-name` · FreeholderNameStepConfig

[![v1](img/change_freeholder-name/v1.thumb.jpg)](img/change_freeholder-name/v1.jpg)

Shown when Check your answers: Change Do you own this property?; Can you provide this freeholder’s details?: Yes (when changing an answer)


### Add freeholders

`freeholders` · FreeholdersInfoStepConfig

[![v1](img/freeholders/v1.thumb.jpg)](img/freeholders/v1.jpg)

Shown when Do you own this property?: No

[![v2](img/freeholders/v2.thumb.jpg)](img/freeholders/v2.jpg)

Shown when Which type of freehold do you have?: Joint tenants


### You’ve added 1 freeholder

`freeholders-list` · FreeholdersListStepConfig

[![v1](img/freeholders-list/v1.thumb.jpg)](img/freeholders-list/v1.jpg)

Shown when Do you own this property?: No

[![v2](img/freeholders-list/v2.thumb.jpg)](img/freeholders-list/v2.jpg)

Shown when Which type of freehold do you have?: Joint tenants

[![v3](img/freeholders-list/v3.thumb.jpg)](img/freeholders-list/v3.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder

[![v4](img/freeholders-list/v4.thumb.jpg)](img/freeholders-list/v4.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Change

[![v5](img/freeholders-list/v5.thumb.jpg)](img/freeholders-list/v5.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Can you provide this freeholder’s details?: No

[![v6](img/freeholders-list/v6.thumb.jpg)](img/freeholders-list/v6.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address

[![v7](img/freeholders-list/v7.thumb.jpg)](img/freeholders-list/v7.jpg)

Shown when Starting point: Property is a sole freehold; Which type of freehold do you have?: Joint tenants

[![v8](img/freeholders-list/v8.thumb.jpg)](img/freeholders-list/v8.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address

[![v9](img/freeholders-list/v9.thumb.jpg)](img/freeholders-list/v9.jpg)

Shown when Starting point: Property is a sole freehold; Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder


### Other people in the ownership chain

`anyone-in-ownership-chain` · AnyoneInOwnershipChainStepConfig

[![v1](img/anyone-in-ownership-chain/v1.thumb.jpg)](img/anyone-in-ownership-chain/v1.jpg)

Shown when Do you own this property?: No


### Can you provide the details of this person in the ownership chain?

`superior-landlord-provide-details` · ProvideSuperiorLandlordDetailsStepConfig

[![v1](img/superior-landlord-provide-details/v1.thumb.jpg)](img/superior-landlord-provide-details/v1.jpg)

Shown when Do you own this property?: No


### What is this person’s name?

`superior-landlord-name` · SuperiorLandlordNameStepConfig

[![v1](img/superior-landlord-name/v1.thumb.jpg)](img/superior-landlord-name/v1.jpg)

Shown when Do you own this property?: No


### Which contact information can you provide for Jane Smith?

`superior-landlord-contact-type` · SuperiorLandlordContactTypeStepConfig

[![v1](img/superior-landlord-contact-type/v1.thumb.jpg)](img/superior-landlord-contact-type/v1.jpg)

Shown when Do you own this property?: No


### What is Jane Smith’s email address?

`superior-landlord-email` · SuperiorLandlordEmailStepConfig

[![v1](img/superior-landlord-email/v1.thumb.jpg)](img/superior-landlord-email/v1.jpg)

Shown when Do you own this property?: No


### You’ve added 1 person in the ownership chain

`superior-landlords-list` · SuperiorLandlordsListStepConfig

[![v1](img/superior-landlords-list/v1.thumb.jpg)](img/superior-landlords-list/v1.jpg)

Shown when Do you own this property?: No

[![v2](img/superior-landlords-list/v2.thumb.jpg)](img/superior-landlords-list/v2.jpg)

Shown when Do you own this property?: No; Can you provide the details of this person in the ownership chain?: No

[![v3](img/superior-landlords-list/v3.thumb.jpg)](img/superior-landlords-list/v3.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address

[![v4](img/superior-landlords-list/v4.thumb.jpg)](img/superior-landlords-list/v4.jpg)

Shown when Do you own this property?: No; You’ve added 1 person in the ownership chain: Add another person in the ownership chain

[![v5](img/superior-landlords-list/v5.thumb.jpg)](img/superior-landlords-list/v5.jpg)

Shown when Starting point: Property has a superior landlord; Do you own this property?: No

[![v6](img/superior-landlords-list/v6.thumb.jpg)](img/superior-landlords-list/v6.jpg)

Shown when Starting point: Property has a superior landlord; Do you own this property?: No; You’ve added 1 person in the ownership chain: Add another person in the ownership chain

[![v7](img/superior-landlords-list/v7.thumb.jpg)](img/superior-landlords-list/v7.jpg)

Shown when Starting point: Property has a superior landlord; Do you own this property?: No; You’ve added 1 person in the ownership chain: Add another person in the ownership chain; Can you provide the details of this person in the ownership chain?: No

[![v8](img/superior-landlords-list/v8.thumb.jpg)](img/superior-landlords-list/v8.jpg)

Shown when Starting point: Property has a superior landlord; Do you own this property?: No; You’ve added 1 person in the ownership chain: Add another person in the ownership chain; Which contact information can you provide for Jane Smith?: Postal address


### Sorry, there is a problem with the service

`/error/update-conflict-error`

[![v1](img/error_update-conflict-error/v1.thumb.jpg)](img/error_update-conflict-error/v1.jpg)

Shown when Do you own this property?: No


### Can you provide this freeholder’s details?

`freeholder-provide-details` · ProvideFreeholderDetailsStepConfig

[![v1](img/freeholder-provide-details/v1.thumb.jpg)](img/freeholder-provide-details/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder


### What is this freeholder’s name?

`freeholder-name` · FreeholderNameStepConfig

[![v1](img/freeholder-name/v1.thumb.jpg)](img/freeholder-name/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder


### Which contact information can you provide for Jane Smith?

`freeholder-contact-type` · FreeholderContactTypeStepConfig

[![v1](img/freeholder-contact-type/v1.thumb.jpg)](img/freeholder-contact-type/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder


### What is Jane Smith’s email address?

`freeholder-email` · FreeholderEmailStepConfig

[![v1](img/freeholder-email/v1.thumb.jpg)](img/freeholder-email/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder


### Are you sure you want to remove this unknown freeholder?

`remove-freeholder` · ConfirmRemoveFreeholderStepConfig

[![v1](img/remove-freeholder/v1.thumb.jpg)](img/remove-freeholder/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Remove

[![v2](img/remove-freeholder/v2.thumb.jpg)](img/remove-freeholder/v2.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; You’ve added 2 freeholders: Remove


### Does Jane Smith have a contact address in the UK?

`superior-landlord-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/superior-landlord-address_address-in-uk/v1.thumb.jpg)](img/superior-landlord-address_address-in-uk/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`superior-landlord-address/lookup-address` · LookupAddressStepConfig

[![v1](img/superior-landlord-address_lookup-address/v1.thumb.jpg)](img/superior-landlord-address_lookup-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### Select Jane Smith’s contact address

`superior-landlord-address/select-address` · SelectAddressStepConfig

[![v1](img/superior-landlord-address_select-address/v1.thumb.jpg)](img/superior-landlord-address_select-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### Are you sure you want to remove Jane Smith?

`remove-superior-landlord` · ConfirmRemoveSuperiorLandlordStepConfig

[![v1](img/remove-superior-landlord/v1.thumb.jpg)](img/remove-superior-landlord/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 person in the ownership chain: Remove

[![v2](img/remove-superior-landlord/v2.thumb.jpg)](img/remove-superior-landlord/v2.jpg)

Shown when Do you own this property?: No; You’ve added 1 person in the ownership chain: Add another person in the ownership chain; You’ve added 2 people in the ownership chain: Remove

[![v3](img/remove-superior-landlord/v3.thumb.jpg)](img/remove-superior-landlord/v3.jpg)

Shown when Starting point: Property has a superior landlord; Do you own this property?: No; You’ve added 1 person in the ownership chain: Remove


### Does Jane Smith have a contact address in the UK?

`freeholder-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/freeholder-address_address-in-uk/v1.thumb.jpg)](img/freeholder-address_address-in-uk/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`freeholder-address/lookup-address` · LookupAddressStepConfig

[![v1](img/freeholder-address_lookup-address/v1.thumb.jpg)](img/freeholder-address_lookup-address/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address


### Select Jane Smith’s contact address

`freeholder-address/select-address` · SelectAddressStepConfig

[![v1](img/freeholder-address_select-address/v1.thumb.jpg)](img/freeholder-address_select-address/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`freeholder-address/manual-address` · ManualAddressStepConfig

[![v1](img/freeholder-address_manual-address/v1.thumb.jpg)](img/freeholder-address_manual-address/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`superior-landlord-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/superior-landlord-address_non-uk-address/v1.thumb.jpg)](img/superior-landlord-address_non-uk-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; Does Jane Smith have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`superior-landlord-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/superior-landlord-address_no-address-found/v1.thumb.jpg)](img/superior-landlord-address_no-address-found/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### What is Jane Smith’s contact address?

`superior-landlord-address/manual-address` · ManualAddressStepConfig

[![v1](img/superior-landlord-address_manual-address/v1.thumb.jpg)](img/superior-landlord-address_manual-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### What is Jane Smith’s contact address?

`freeholder-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/freeholder-address_non-uk-address/v1.thumb.jpg)](img/freeholder-address_non-uk-address/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address; Does Jane Smith have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`freeholder-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/freeholder-address_no-address-found/v1.thumb.jpg)](img/freeholder-address_no-address-found/v1.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ

