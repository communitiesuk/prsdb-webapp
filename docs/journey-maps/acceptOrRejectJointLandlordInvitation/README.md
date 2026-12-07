# Accept or reject a joint landlord invitation journey map

Generated 2026-12-07T17:02:18.065053200Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c0["Landlord registration"]
        subgraph c1["Identity"]
            n5["You have not proven your identity using GOV.UK One Login"]
            n6["What is your full name?"]
            n7["What is your date of birth?"]
            n23["Confirm your name and date of birth"]
            n80{"Identity verifying"}
        end
        subgraph c2["Org landlord registration"]
            subgraph c3["Org address"]
                subgraph c4["Address"]
                    n12["What is your home address?"]
                    n13["Select your home address"]
                    n26["What is your organisation’s address?"]
                    n27["Select your organisation’s address"]
                    n48["No matching address in the UK found for ZZ9 9ZZ and 1"]
                    n49["What is your home address?"]
                    n51["No matching address in the UK found for ZZ9 9ZZ and 1"]
                    n52["What is your organisation’s address?"]
                    n58["What is the lead trustee’s contact address?"]
                    n59["Select the lead trustee’s contact address"]
                    n68["What is their contact address?"]
                    n69["Select their contact address"]
                    n72["No matching address in the UK found for ZZ9 9ZZ and 1"]
                    n73["What is the lead trustee’s contact address?"]
                    n75["No matching address in the UK found for ZZ9 9ZZ and 1"]
                    n76["What is their contact address?"]
                end
                n25["Does your organisation have a UK address?"]
                n50["What is your organisation’s address?"]
            end
            subgraph c5["Lead trustee"]
                subgraph c6["Trustee address"]
                    n57["Does the lead trustee have a contact address in the UK?"]
                    n71["What is the lead trustee’s contact address?"]
                end
                n53["What is the lead trustee’s full name?"]
                n54["What is the lead trustee’s date of birth?"]
                n55["What is the lead trustee’s email address?"]
                n56["What is the lead trustee’s phone number?"]
            end
            subgraph c7["Org charity"]
                n31["Is your organisation a registered charity?"]
                n32["Who is your charity registered with?"]
                n33["What is your organisation’s charity number?"]
                n60["What is your organisation’s charity number?"]
                n61["What is your organisation’s charity number?"]
            end
            subgraph c8["Org companies house"]
                n34["Is your organisation registered with Companies House?"]
                n35["What is your organisation’s company number?"]
            end
            subgraph c9["Org gov body"]
                subgraph c10["Org gov body members"]
                    subgraph c11["Gov body member address"]
                        n67["Do they have a contact address in the UK?"]
                        n74["What is their contact address?"]
                    end
                    n64["Who do you want to provide details for?"]
                    n65["What is their full name?"]
                    n66["What is their date of birth?"]
                    n70["You’ve added 1 person"]
                    n83{"Has any gov body members"}
                    n84{"Has any gov body members"}
                    n86{"Remove gov body member"}
                end
                n62["Providing details about your organisation’s governing body"]
                n63["You need to provide more information to register"]
                n85{"Gov body members back routing"}
            end
            n24["What is the name of your organisation?"]
            n28["What is your organisation’s email address?"]
            n29["What is your organisation’s phone number?"]
            n30["Select your organisation’s type"]
            n36["Who is the main contact for your organisation?"]
        end
        subgraph c12["Landlord address"]
            n11["Do you live in the UK?"]
            n47["What is your home address?"]
        end
        n4["How we use your data"]
        n8["What is your email address?"]
        n9["What is your phone number?"]
        n10["Are you registering as an individual or an organisation?"]
        n14["Check your answers (10 variants)"]
    end
    subgraph c13["Org companies house change gov body"]
    end
    subgraph c14["Changing answers"]
        n15["What is the name of your organisation?"]
        n16["Does your organisation have a UK address?"]
        n17["What is your organisation’s address?"]
        n18["What is your organisation’s address?"]
        n19["Select your organisation’s address"]
        n20["What is your organisation’s email address?"]
        n21["What is your home address?"]
        n22["What is your home address?"]
        n37["You must provide trustee details"]
        n38["What is the lead trustee’s full name?"]
        n39["What is the lead trustee’s date of birth?"]
        n40["What is the lead trustee’s email address?"]
        n41["What is your organisation’s charity number?"]
        n42["What is your organisation’s charity number?"]
        n43["Your new answer affects other sections of your landlord record"]
        n44["Who do you want to provide details for?"]
        n45["What is their full name?"]
        n46["What is their date of birth?"]
    end
    n0["Tell us if you’re a joint landlord for a property"]
    n1(["Invitation rejected"])
    n2["Confirm that you’re a joint landlord for this property (2 variants)"]
    n3(["Added as joint landlord"])
    n77(["2 Fake Way England"])
    n78["There was a problem with this invitation link"]
    n79{"Check user role"}
    n81{"Org type update routing"}
    n82{"Org companies house update routing"}
    n87{"Validate token"}
    journeyStart -->|"Link in the invitation email"| n87
    n0 -->|"Yes (you’ll need to sign in with GOV.UK One Login)"| n79
    n79 -->|"User is already registered as landlord"| n2
    n0 -->|"No"| n1
    n2 --> n3
    n79 -->|"User not registered as landlord"| n4
    n4 --> n80
    n80 -->|"Not verified"| n5
    n80 -->|"Verified"| n23
    n5 --> n6
    n6 --> n7
    n7 --> n8
    n8 --> n9
    n9 --> n10
    n10 -->|"Individual"| n11
    n10 -->|"Organisation"| n24
    n11 -->|"Yes"| n12
    n11 -->|"No"| n47
    n12 -->|"Find address"| n13
    n12 -->|"Postcode: ZZ9 9ZZ"| n48
    n13 -->|"1 Fictional Road / 2 Fake Way"| n14
    n13 -->|"I want to manually enter my address"| n49
    n13 -->|"Search again"| n12
    n14 --> n79
    n10 -.->|"Organisation"| n15
    n15 -.->|"Continue"| n16
    n16 -.->|"Yes"| n17
    n16 -.->|"No"| n18
    n17 -.->|"Find address"| n19
    n18 -.->|"Continue"| n20
    n11 -.->|"No"| n21
    n21 -.->|"Continue"| n14
    n13 -.->|"I want to manually enter my address"| n22
    n22 -.->|"Continue"| n14
    n23 --> n8
    n24 --> n25
    n25 -->|"Yes"| n26
    n25 -->|"No"| n50
    n26 -->|"Find address"| n27
    n26 -->|"Postcode: ZZ9 9ZZ"| n51
    n27 -->|"1 Fictional Road / 2 Fake Way"| n28
    n27 -->|"I want to manually enter my address"| n52
    n27 -->|"Search again"| n26
    n28 --> n29
    n29 --> n30
    n30 -->|"Company / Charity / None of these"| n31
    n30 -->|"Trust / Company, Charity, Trust"| n53
    n31 -->|"Yes"| n32
    n31 -->|"No"| n34
    n32 -->|"Charities Commission of England and Wales"| n33
    n32 -->|"Charities Commission of Northern Ireland"| n60
    n32 -->|"Scottish Charity Regulator"| n61
    n32 -->|"None of these"| n34
    n33 --> n34
    n34 -->|"Yes"| n35
    n34 -->|"No"| n62
    n35 --> n36
    n36 --> n14
    n81 -.->|"Adding trust"| n37
    n37 -.->|"Continue with the change"| n38
    n38 -.->|"Continue"| n39
    n39 -.->|"Continue"| n40
    n32 -.->|"Charities Commission of Northern Ireland"| n41
    n32 -.->|"Scottish Charity Regulator"| n42
    n41 -.->|"Continue"| n14
    n42 -.->|"Continue"| n14
    n82 -.->|"Changed to non company"| n43
    n43 -.->|"Continue to other sections"| n83
    n83 -.->|"No members"| n44
    n44 -.->|"Director / Trustee and 2 more"| n45
    n45 -.->|"Continue"| n46
    n47 --> n14
    n48 -->|"Enter address manually"| n49
    n48 -->|"search again"| n12
    n49 --> n14
    n50 --> n28
    n51 -->|"Enter address manually"| n52
    n51 -->|"search again"| n26
    n52 --> n28
    n53 --> n54
    n54 --> n55
    n55 --> n56
    n56 --> n57
    n57 -->|"Yes"| n58
    n57 -->|"No"| n71
    n58 -->|"Find address"| n59
    n58 -->|"Postcode: ZZ9 9ZZ"| n72
    n59 -->|"1 Fictional Road / 2 Fake Way"| n31
    n59 -->|"I want to manually enter my address"| n73
    n59 -->|"Search again"| n58
    n60 --> n34
    n61 --> n34
    n62 -->|"Continue"| n84
    n84 -->|"No members"| n64
    n62 -->|"I do not have these details"| n63
    n64 --> n65
    n65 --> n66
    n66 --> n67
    n67 -->|"Yes"| n68
    n67 -->|"No"| n74
    n68 -->|"Find address"| n69
    n68 -->|"Postcode: ZZ9 9ZZ"| n75
    n69 -->|"1 Fictional Road / 2 Fake Way"| n70
    n69 -->|"I want to manually enter my address"| n76
    n69 -->|"Search again"| n68
    n70 -->|"Continue"| n85
    n85 -->|"Some members"| n36
    n70 -->|"Add another person / Change Person 1"| n64
    n70 -->|"Remove Person 1"| n86
    n86 --> n62
    n71 --> n31
    n72 -->|"Enter address manually"| n73
    n72 -->|"search again"| n58
    n73 --> n31
    n74 --> n70
    n75 -->|"Enter address manually"| n76
    n75 -->|"search again"| n68
    n76 --> n70
    n79 -->|"User is already landlord on property"| n77
    n87 -->|"Valid"| n0
    n87 -->|"Invalid"| n78
    n86 -->|"No members"| n85
    n86 -.->|"Some members (not walked)"| n70
    n84 -.->|"Some members (not walked)"| n70
    n85 -->|"No members"| n62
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
    class n3 terminal
    class n15 change
    class n16 change
    class n17 change
    class n18 change
    class n19 change
    class n20 change
    class n21 change
    class n22 change
    class n37 change
    class n38 change
    class n39 change
    class n40 change
    class n41 change
    class n42 change
    class n43 change
    class n44 change
    class n45 change
    class n46 change
    class n77 terminal
    class n79 decision
    class n80 decision
    class n81 decision
    class n82 decision
    class n83 decision
    class n84 decision
    class n85 decision
    class n86 decision
    class n87 decision
    class n87 entryPoint
```

## Pages

### Tell us if you’re a joint landlord for a property

`accept-or-reject` · AcceptOrRejectStepConfig

[![v1](img/accept-or-reject/v1.thumb.jpg)](img/accept-or-reject/v1.jpg)

Shown on the default route


### Invitation rejected

`/landlord/joint-landlord-invitation/invitation-rejected-confirmation`

[![v1](img/landlord_joint-landlord-invitation_invitation-rejected-confirmation/v1.thumb.jpg)](img/landlord_joint-landlord-invitation_invitation-rejected-confirmation/v1.jpg)

Shown when Tell us if you’re a joint landlord for a property: No


### Confirm that you’re a joint landlord for this property

`confirm-landlord-for-property` · ConfirmYouAreALandlordForThisPropertyStepConfig

[![v1](img/confirm-landlord-for-property/v1.thumb.jpg)](img/confirm-landlord-for-property/v1.jpg)

Shown on the default route

[![v2](img/confirm-landlord-for-property/v2.thumb.jpg)](img/confirm-landlord-for-property/v2.jpg)

Shown when Starting point: Invited user is not a landlord


### Added as joint landlord

`/landlord/joint-landlord-invitation/property-joined-confirmation`

[![v1](img/landlord_joint-landlord-invitation_property-joined-confirmation/v1.thumb.jpg)](img/landlord_joint-landlord-invitation_property-joined-confirmation/v1.jpg)

Shown on the default route


### How we use your data

`privacy-notice` · PrivacyNoticeStepConfig

[![v1](img/privacy-notice/v1.thumb.jpg)](img/privacy-notice/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### You have not proven your identity using GOV.UK One Login

`identity-not-verified` · IdentityNotVerifiedStepConfig

[![v1](img/identity-not-verified/v1.thumb.jpg)](img/identity-not-verified/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### What is your full name?

`name` · NameStepConfig

[![v1](img/name/v1.thumb.jpg)](img/name/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### What is your date of birth?

`date-of-birth` · DateOfBirthStepConfig

[![v1](img/date-of-birth/v1.thumb.jpg)](img/date-of-birth/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### What is your email address?

`email` · EmailStepConfig

[![v1](img/email/v1.thumb.jpg)](img/email/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### What is your phone number?

`phone-number` · PhoneNumberStepConfig

[![v1](img/phone-number/v1.thumb.jpg)](img/phone-number/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### Are you registering as an individual or an organisation?

`landlord-type` · LandlordTypeStepConfig

[![v1](img/landlord-type/v1.thumb.jpg)](img/landlord-type/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### Do you live in the UK?

`address-in-uk` · AddressInUkStepConfig

[![v1](img/address-in-uk/v1.thumb.jpg)](img/address-in-uk/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### What is your home address?

`lookup-address` · LookupAddressStepConfig

[![v1](img/lookup-address/v1.thumb.jpg)](img/lookup-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### Select your home address

`select-address` · SelectAddressStepConfig

[![v1](img/select-address/v1.thumb.jpg)](img/select-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord


### Check your answers

`check-answers` · LandlordRegistrationCyaStepConfig

[![v1](img/check-answers/v1.thumb.jpg)](img/check-answers/v1.jpg)

Shown when Starting point: Invited user is not a landlord

[![v2](img/check-answers/v2.thumb.jpg)](img/check-answers/v2.jpg)

Shown when Starting point: Invited user is not a landlord; One Login identity check: Identity verified

[![v3](img/check-answers/v3.thumb.jpg)](img/check-answers/v3.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation

[![v4](img/check-answers/v4.thumb.jpg)](img/check-answers/v4.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust

[![v5](img/check-answers/v5.thumb.jpg)](img/check-answers/v5.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation a registered charity?: No

[![v6](img/check-answers/v6.thumb.jpg)](img/check-answers/v6.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: None of these

[![v7](img/check-answers/v7.thumb.jpg)](img/check-answers/v7.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No

[![v8](img/check-answers/v8.thumb.jpg)](img/check-answers/v8.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Who do you want to provide details for?: Trustee

[![v9](img/check-answers/v9.thumb.jpg)](img/check-answers/v9.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Who do you want to provide details for?: Partner

[![v10](img/check-answers/v10.thumb.jpg)](img/check-answers/v10.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Who do you want to provide details for?: Other member of the governing body


### What is the name of your organisation?

`organisation-name` · OrgNameStepConfig

[![v1](img/change_organisation-name/v1.thumb.jpg)](img/change_organisation-name/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Landlord type; Are you registering as an individual or an organisation?: Organisation (when changing an answer)


### Does your organisation have a UK address?

`organisation-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/change_organisation-address_address-in-uk/v1.thumb.jpg)](img/change_organisation-address_address-in-uk/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Landlord type (when changing an answer)


### What is your organisation’s address?

`organisation-address/lookup-address` · LookupAddressStepConfig

[![v1](img/change_organisation-address_lookup-address/v1.thumb.jpg)](img/change_organisation-address_lookup-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Landlord type; Does your organisation have a UK address?: Yes (when changing an answer)


### What is your organisation’s address?

`organisation-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/change_organisation-address_non-uk-address/v1.thumb.jpg)](img/change_organisation-address_non-uk-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Landlord type; Does your organisation have a UK address?: No (when changing an answer)


### Select your organisation’s address

`organisation-address/select-address` · SelectAddressStepConfig

[![v1](img/change_organisation-address_select-address/v1.thumb.jpg)](img/change_organisation-address_select-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Landlord type (when changing an answer)


### What is your organisation’s email address?

`organisation-email` · OrgEmailStepConfig

[![v1](img/change_organisation-email/v1.thumb.jpg)](img/change_organisation-email/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Landlord type (when changing an answer)


### What is your home address?

`non-uk-address` · ManualAddressStepConfig

[![v1](img/change_non-uk-address/v1.thumb.jpg)](img/change_non-uk-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Home address; Do you live in the UK?: No (when changing an answer)


### What is your home address?

`manual-address` · ManualAddressStepConfig

[![v1](img/change_manual-address/v1.thumb.jpg)](img/change_manual-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Check your answers: Change Home address; Select your home address: I want to manually enter my address (when changing an answer)


### Confirm your name and date of birth

`confirm-identity` · ConfirmIdentityStepConfig

[![v1](img/confirm-identity/v1.thumb.jpg)](img/confirm-identity/v1.jpg)

Shown when Starting point: Invited user is not a landlord; One Login identity check: Identity verified


### What is the name of your organisation?

`organisation-name` · OrgNameStepConfig

[![v1](img/organisation-name/v1.thumb.jpg)](img/organisation-name/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Does your organisation have a UK address?

`organisation-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/organisation-address_address-in-uk/v1.thumb.jpg)](img/organisation-address_address-in-uk/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### What is your organisation’s address?

`organisation-address/lookup-address` · LookupAddressStepConfig

[![v1](img/organisation-address_lookup-address/v1.thumb.jpg)](img/organisation-address_lookup-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Select your organisation’s address

`organisation-address/select-address` · SelectAddressStepConfig

[![v1](img/organisation-address_select-address/v1.thumb.jpg)](img/organisation-address_select-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### What is your organisation’s email address?

`organisation-email` · OrgEmailStepConfig

[![v1](img/organisation-email/v1.thumb.jpg)](img/organisation-email/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### What is your organisation’s phone number?

`organisation-phone-number` · OrgPhoneNumberStepConfig

[![v1](img/organisation-phone-number/v1.thumb.jpg)](img/organisation-phone-number/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Select your organisation’s type

`organisation-type` · OrgTypeStepConfig

[![v1](img/organisation-type/v1.thumb.jpg)](img/organisation-type/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Is your organisation a registered charity?

`organisation-charity` · OrgIsRegisteredCharityStepConfig

[![v1](img/organisation-charity/v1.thumb.jpg)](img/organisation-charity/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Who is your charity registered with?

`organisation-charity-registered-with` · OrgCharityRegisteredWithStepConfig

[![v1](img/organisation-charity-registered-with/v1.thumb.jpg)](img/organisation-charity-registered-with/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### What is your organisation’s charity number?

`organisation-charity-number` · OrgCharityNumberEnglandAndWalesStepConfig

[![v1](img/organisation-charity-number/v1.thumb.jpg)](img/organisation-charity-number/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Is your organisation registered with Companies House?

`organisation-companies-house` · OrgIsRegisteredCompanyStepConfig

[![v1](img/organisation-companies-house/v1.thumb.jpg)](img/organisation-companies-house/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### What is your organisation’s company number?

`organisation-company-number` · OrgCompanyNumberStepConfig

[![v1](img/organisation-company-number/v1.thumb.jpg)](img/organisation-company-number/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### Who is the main contact for your organisation?

`organisation-main-contact` · OrgMainContactStepConfig

[![v1](img/organisation-main-contact/v1.thumb.jpg)](img/organisation-main-contact/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation


### You must provide trustee details

`organisation-type-trust-interruption` · OrgTypeTrustInterruptionStepConfig

[![v1](img/change_organisation-type-trust-interruption/v1.thumb.jpg)](img/change_organisation-type-trust-interruption/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type; Select your organisation’s type: Trust (when changing an answer)


### What is the lead trustee’s full name?

`lead-trustee-name` · LeadTrusteeNameStepConfig

[![v1](img/change_lead-trustee-name/v1.thumb.jpg)](img/change_lead-trustee-name/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### What is the lead trustee’s date of birth?

`lead-trustee-dob` · LeadTrusteeDobStepConfig

[![v1](img/change_lead-trustee-dob/v1.thumb.jpg)](img/change_lead-trustee-dob/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### What is the lead trustee’s email address?

`lead-trustee-email` · LeadTrusteeEmailStepConfig

[![v1](img/change_lead-trustee-email/v1.thumb.jpg)](img/change_lead-trustee-email/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### What is your organisation’s charity number?

`organisation-charity-number-northern-ireland` · OrgCharityNumberNorthernIrelandStepConfig

[![v1](img/change_organisation-charity-number-northern-ireland/v1.thumb.jpg)](img/change_organisation-charity-number-northern-ireland/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity; Who is your charity registered with?: Charities Commission of Northern Ireland (when changing an answer)


### What is your organisation’s charity number?

`organisation-charity-number-scotland` · OrgCharityNumberScotlandStepConfig

[![v1](img/change_organisation-charity-number-scotland/v1.thumb.jpg)](img/change_organisation-charity-number-scotland/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity; Who is your charity registered with?: Scottish Charity Regulator (when changing an answer)


### Your new answer affects other sections of your landlord record

`organisation-companies-house-interruption` · OrgCompaniesHouseInterruptionStepConfig

[![v1](img/change_organisation-companies-house-interruption/v1.thumb.jpg)](img/change_organisation-companies-house-interruption/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House; Is your organisation registered with Companies House?: No (when changing an answer)


### Who do you want to provide details for?

`organisation-governing-body-who-to-provide` · OrgGovBodyWhoToProvideStepConfig

[![v1](img/change_organisation-governing-body-who-to-provide/v1.thumb.jpg)](img/change_organisation-governing-body-who-to-provide/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House (when changing an answer)


### What is their full name?

`organisation-governing-body-member-name` · OrgGovBodyMemberNameStepConfig

[![v1](img/change_organisation-governing-body-member-name/v1.thumb.jpg)](img/change_organisation-governing-body-member-name/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House; Who do you want to provide details for?: Director (when changing an answer)


### What is their date of birth?

`organisation-governing-body-member-dob` · OrgGovBodyMemberDobStepConfig

[![v1](img/change_organisation-governing-body-member-dob/v1.thumb.jpg)](img/change_organisation-governing-body-member-dob/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House (when changing an answer)


### What is your home address?

`non-uk-address` · ManualAddressStepConfig

[![v1](img/non-uk-address/v1.thumb.jpg)](img/non-uk-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Do you live in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`no-address-found` · NoAddressFoundStepConfig

[![v1](img/no-address-found/v1.thumb.jpg)](img/no-address-found/v1.jpg)

Shown when Starting point: Invited user is not a landlord; What is your home address?: Postcode: ZZ9 9ZZ


### What is your home address?

`manual-address` · ManualAddressStepConfig

[![v1](img/manual-address/v1.thumb.jpg)](img/manual-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; What is your home address?: Postcode: ZZ9 9ZZ


### What is your organisation’s address?

`organisation-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/organisation-address_non-uk-address/v1.thumb.jpg)](img/organisation-address_non-uk-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Does your organisation have a UK address?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`organisation-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/organisation-address_no-address-found/v1.thumb.jpg)](img/organisation-address_no-address-found/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; What is your organisation’s address?: Postcode: ZZ9 9ZZ


### What is your organisation’s address?

`organisation-address/manual-address` · ManualAddressStepConfig

[![v1](img/organisation-address_manual-address/v1.thumb.jpg)](img/organisation-address_manual-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; What is your organisation’s address?: Postcode: ZZ9 9ZZ


### What is the lead trustee’s full name?

`lead-trustee-name` · LeadTrusteeNameStepConfig

[![v1](img/lead-trustee-name/v1.thumb.jpg)](img/lead-trustee-name/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s date of birth?

`lead-trustee-dob` · LeadTrusteeDobStepConfig

[![v1](img/lead-trustee-dob/v1.thumb.jpg)](img/lead-trustee-dob/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s email address?

`lead-trustee-email` · LeadTrusteeEmailStepConfig

[![v1](img/lead-trustee-email/v1.thumb.jpg)](img/lead-trustee-email/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s phone number?

`lead-trustee-phone` · LeadTrusteePhoneStepConfig

[![v1](img/lead-trustee-phone/v1.thumb.jpg)](img/lead-trustee-phone/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### Does the lead trustee have a contact address in the UK?

`lead-trustee-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/lead-trustee-address_address-in-uk/v1.thumb.jpg)](img/lead-trustee-address_address-in-uk/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s contact address?

`lead-trustee-address/lookup-address` · LookupAddressStepConfig

[![v1](img/lead-trustee-address_lookup-address/v1.thumb.jpg)](img/lead-trustee-address_lookup-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### Select the lead trustee’s contact address

`lead-trustee-address/select-address` · SelectAddressStepConfig

[![v1](img/lead-trustee-address_select-address/v1.thumb.jpg)](img/lead-trustee-address_select-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is your organisation’s charity number?

`organisation-charity-number-northern-ireland` · OrgCharityNumberNorthernIrelandStepConfig

[![v1](img/organisation-charity-number-northern-ireland/v1.thumb.jpg)](img/organisation-charity-number-northern-ireland/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: Charities Commission of Northern Ireland


### What is your organisation’s charity number?

`organisation-charity-number-scotland` · OrgCharityNumberScotlandStepConfig

[![v1](img/organisation-charity-number-scotland/v1.thumb.jpg)](img/organisation-charity-number-scotland/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: Scottish Charity Regulator


### Providing details about your organisation’s governing body

`organisation-governing-body-details` · OrgGovBodyDetailsStepConfig

[![v1](img/organisation-governing-body-details/v1.thumb.jpg)](img/organisation-governing-body-details/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### You need to provide more information to register

`organisation-governing-body-must-provide-info` · OrgGovBodyMustProvideInfoStepConfig

[![v1](img/organisation-governing-body-must-provide-info/v1.thumb.jpg)](img/organisation-governing-body-must-provide-info/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Providing details about your organisation’s governing body: I do not have these details


### Who do you want to provide details for?

`organisation-governing-body-who-to-provide` · OrgGovBodyWhoToProvideStepConfig

[![v1](img/organisation-governing-body-who-to-provide/v1.thumb.jpg)](img/organisation-governing-body-who-to-provide/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### What is their full name?

`organisation-governing-body-member-name` · OrgGovBodyMemberNameStepConfig

[![v1](img/organisation-governing-body-member-name/v1.thumb.jpg)](img/organisation-governing-body-member-name/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### What is their date of birth?

`organisation-governing-body-member-dob` · OrgGovBodyMemberDobStepConfig

[![v1](img/organisation-governing-body-member-dob/v1.thumb.jpg)](img/organisation-governing-body-member-dob/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### Do they have a contact address in the UK?

`organisation-governing-body-member-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/organisation-governing-body-member-address_address-in-uk/v1.thumb.jpg)](img/organisation-governing-body-member-address_address-in-uk/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### What is their contact address?

`organisation-governing-body-member-address/lookup-address` · LookupAddressStepConfig

[![v1](img/organisation-governing-body-member-address_lookup-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_lookup-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### Select their contact address

`organisation-governing-body-member-address/select-address` · SelectAddressStepConfig

[![v1](img/organisation-governing-body-member-address_select-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_select-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### You’ve added 1 person

`organisation-governing-body-member-list` · OrgGovBodyMemberListStepConfig

[![v1](img/organisation-governing-body-member-list/v1.thumb.jpg)](img/organisation-governing-body-member-list/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### What is the lead trustee’s contact address?

`lead-trustee-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/lead-trustee-address_non-uk-address/v1.thumb.jpg)](img/lead-trustee-address_non-uk-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; Does the lead trustee have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`lead-trustee-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/lead-trustee-address_no-address-found/v1.thumb.jpg)](img/lead-trustee-address_no-address-found/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; What is the lead trustee’s contact address?: Postcode: ZZ9 9ZZ


### What is the lead trustee’s contact address?

`lead-trustee-address/manual-address` · ManualAddressStepConfig

[![v1](img/lead-trustee-address_manual-address/v1.thumb.jpg)](img/lead-trustee-address_manual-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; What is the lead trustee’s contact address?: Postcode: ZZ9 9ZZ


### What is their contact address?

`organisation-governing-body-member-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/organisation-governing-body-member-address_non-uk-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_non-uk-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Do they have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`organisation-governing-body-member-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/organisation-governing-body-member-address_no-address-found/v1.thumb.jpg)](img/organisation-governing-body-member-address_no-address-found/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; What is their contact address?: Postcode: ZZ9 9ZZ


### What is their contact address?

`organisation-governing-body-member-address/manual-address` · ManualAddressStepConfig

[![v1](img/organisation-governing-body-member-address_manual-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_manual-address/v1.jpg)

Shown when Starting point: Invited user is not a landlord; Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; What is their contact address?: Postcode: ZZ9 9ZZ


### 2 Fake Way England

`/landlord/property-details/1`

[![v1](img/landlord_property-details_1/v1.thumb.jpg)](img/landlord_property-details_1/v1.jpg)

Shown when Starting point: Invited user is already a landlord for the property; Tell us if you’re a joint landlord for a property: Yes (you’ll need to sign in with GOV.UK One Login)


### There was a problem with this invitation link

`invite-unavailable` · InviteUnavailableStepConfig

[![v1](img/invite-unavailable/v1.thumb.jpg)](img/invite-unavailable/v1.jpg)

Shown when Starting point: Invitation has expired

