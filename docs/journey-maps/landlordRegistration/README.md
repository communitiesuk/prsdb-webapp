# Register as a landlord journey map

Generated 2026-12-07T16:31:37.380642100Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c0["Register as a landlord"]
        subgraph c1["Landlord registration"]
            subgraph c2["Identity"]
                n1["You have not proven your identity using GOV.UK One Login"]
                n2["What is your full name? (2 variants)"]
                n3["What is your date of birth? (2 variants)"]
                n20["Confirm your name and date of birth"]
                n74{"Identity verifying"}
            end
            subgraph c3["Org landlord registration"]
                subgraph c4["Org address"]
                    subgraph c5["Address"]
                        n8["What is your home address? (2 variants)"]
                        n9["Select your home address (2 variants)"]
                        n23["What is your organisation’s address?"]
                        n24["Select your organisation’s address"]
                        n45["No matching address in the UK found for ZZ9 9ZZ and 1"]
                        n46["What is your home address?"]
                        n48["No matching address in the UK found for ZZ9 9ZZ and 1"]
                        n49["What is your organisation’s address?"]
                        n55["What is the lead trustee’s contact address?"]
                        n56["Select the lead trustee’s contact address"]
                        n65["What is their contact address?"]
                        n66["Select their contact address"]
                        n69["No matching address in the UK found for ZZ9 9ZZ and 1"]
                        n70["What is the lead trustee’s contact address?"]
                        n72["No matching address in the UK found for ZZ9 9ZZ and 1"]
                        n73["What is their contact address?"]
                    end
                    n22["Does your organisation have a UK address? (2 variants)"]
                    n47["What is your organisation’s address?"]
                end
                subgraph c6["Lead trustee"]
                    subgraph c7["Trustee address"]
                        n54["Does the lead trustee have a contact address in the UK?"]
                        n68["What is the lead trustee’s contact address?"]
                    end
                    n50["What is the lead trustee’s full name? (2 variants)"]
                    n51["What is the lead trustee’s date of birth?"]
                    n52["What is the lead trustee’s email address?"]
                    n53["What is the lead trustee’s phone number?"]
                end
                subgraph c8["Org charity"]
                    n28["Is your organisation a registered charity? (2 variants)"]
                    n29["Who is your charity registered with? (2 variants)"]
                    n30["What is your organisation’s charity number? (2 variants)"]
                    n57["What is your organisation’s charity number? (2 variants)"]
                    n58["What is your organisation’s charity number? (2 variants)"]
                end
                subgraph c9["Org companies house"]
                    n31["Is your organisation registered with Companies House? (2 variants)"]
                    n32["What is your organisation’s company number? (2 variants)"]
                end
                subgraph c10["Org gov body"]
                    subgraph c11["Org gov body members"]
                        subgraph c12["Gov body member address"]
                            n64["Do they have a contact address in the UK?"]
                            n71["What is their contact address?"]
                        end
                        n61["Who do you want to provide details for? (2 variants)"]
                        n62["What is their full name?"]
                        n63["What is their date of birth?"]
                        n67["You’ve added 1 person (2 variants)"]
                        n77{"Has any gov body members"}
                        n78{"Has any gov body members"}
                        n80{"Remove gov body member"}
                    end
                    n59["Providing details about your organisation’s governing body (2 variants)"]
                    n60["You need to provide more information to register (2 variants)"]
                    n79{"Gov body members back routing"}
                end
                n21["What is the name of your organisation? (2 variants)"]
                n25["What is your organisation’s email address? (2 variants)"]
                n26["What is your organisation’s phone number? (2 variants)"]
                n27["Select your organisation’s type (2 variants)"]
                n33["Who is the main contact for your organisation? (2 variants)"]
            end
            subgraph c13["Landlord address"]
                n7["Do you live in the UK? (2 variants)"]
                n44["What is your home address?"]
            end
            n0["How we use your data"]
            n4["What is your email address? (2 variants)"]
            n5["What is your phone number? (2 variants)"]
            n6["Are you registering as an individual or an organisation? (2 variants)"]
            n10["Check your answers (10 variants)"]
        end
    end
    subgraph c14["Org companies house change gov body"]
    end
    subgraph c15["Changing answers"]
        n12["What is the name of your organisation?"]
        n13["Does your organisation have a UK address?"]
        n14["What is your organisation’s address?"]
        n15["What is your organisation’s address?"]
        n16["Select your organisation’s address"]
        n17["What is your organisation’s email address?"]
        n18["What is your home address?"]
        n19["What is your home address?"]
        n34["You must provide trustee details"]
        n35["What is the lead trustee’s full name?"]
        n36["What is the lead trustee’s date of birth?"]
        n37["What is the lead trustee’s email address?"]
        n38["What is your organisation’s charity number?"]
        n39["What is your organisation’s charity number?"]
        n40["Your new answer affects other sections of your landlord record"]
        n41["Who do you want to provide details for?"]
        n42["What is their full name?"]
        n43["What is their date of birth?"]
    end
    n11(["Registered as a landlord (2 variants)"])
    n75{"Org type update routing"}
    n76{"Org companies house update routing"}
    journeyStart --> n0
    n0 --> n74
    n74 -->|"Not verified"| n1
    n74 -->|"Verified"| n20
    n1 --> n2
    n2 --> n3
    n3 --> n4
    n4 --> n5
    n5 --> n6
    n6 -->|"Individual"| n7
    n6 -->|"Organisation"| n21
    n7 -->|"Yes"| n8
    n7 -->|"No"| n44
    n8 -->|"Find address"| n9
    n8 -->|"Postcode: ZZ9 9ZZ"| n45
    n9 -->|"1 PRSDB Square, EG1 2AA / 2 PRSDB Square, EG1 2AA and 3 more"| n10
    n9 -->|"I want to manually enter my address"| n46
    n9 -->|"Search again"| n8
    n10 --> n11
    n6 -.->|"Organisation"| n12
    n12 -.->|"Continue"| n13
    n13 -.->|"Yes"| n14
    n13 -.->|"No"| n15
    n14 -.->|"Find address"| n16
    n15 -.->|"Continue"| n17
    n7 -.->|"No"| n18
    n18 -.->|"Continue"| n10
    n9 -.->|"I want to manually enter my address"| n19
    n19 -.->|"Continue"| n10
    n20 --> n4
    n21 --> n22
    n22 -->|"Yes"| n23
    n22 -->|"No"| n47
    n23 -->|"Find address"| n24
    n23 -->|"Postcode: ZZ9 9ZZ"| n48
    n24 -->|"1 PRSDB Square, EG1 2AA / 2 PRSDB Square, EG1 2AA and 3 more"| n25
    n24 -->|"I want to manually enter my address"| n49
    n24 -->|"Search again"| n23
    n25 --> n26
    n26 --> n27
    n27 -->|"Company / Charity / None of these"| n28
    n27 -->|"Trust / Company, Charity, Trust"| n50
    n28 -->|"Yes"| n29
    n28 -->|"No"| n31
    n29 -->|"Charities Commission of England and Wales"| n30
    n29 -->|"Charities Commission of Northern Ireland"| n57
    n29 -->|"Scottish Charity Regulator"| n58
    n29 -->|"None of these"| n31
    n30 --> n31
    n31 -->|"Yes"| n32
    n31 -->|"No"| n59
    n32 --> n33
    n33 --> n10
    n75 -.->|"Adding trust"| n34
    n34 -.->|"Continue with the change"| n35
    n35 -.->|"Continue"| n36
    n36 -.->|"Continue"| n37
    n29 -.->|"Charities Commission of Northern Ireland"| n38
    n29 -.->|"Scottish Charity Regulator"| n39
    n38 -.->|"Continue"| n10
    n39 -.->|"Continue"| n10
    n76 -.->|"Changed to non company"| n40
    n40 -.->|"Continue to other sections"| n77
    n77 -.->|"No members"| n41
    n41 -.->|"Director / Trustee and 2 more"| n42
    n42 -.->|"Continue"| n43
    n44 --> n10
    n45 -->|"Enter address manually"| n46
    n45 -->|"search again"| n8
    n46 --> n10
    n47 --> n25
    n48 -->|"Enter address manually"| n49
    n48 -->|"search again"| n23
    n49 --> n25
    n50 --> n51
    n51 --> n52
    n52 --> n53
    n53 --> n54
    n54 -->|"Yes"| n55
    n54 -->|"No"| n68
    n55 -->|"Find address"| n56
    n55 -->|"Postcode: ZZ9 9ZZ"| n69
    n56 -->|"1 PRSDB Square, EG1 2AA / 2 PRSDB Square, EG1 2AA and 3 more"| n28
    n56 -->|"I want to manually enter my address"| n70
    n56 -->|"Search again"| n55
    n57 --> n31
    n58 --> n31
    n59 -->|"Continue"| n78
    n78 -->|"No members"| n61
    n59 -->|"I do not have these details"| n60
    n61 --> n62
    n62 --> n63
    n63 --> n64
    n64 -->|"Yes"| n65
    n64 -->|"No"| n71
    n65 -->|"Find address"| n66
    n65 -->|"Postcode: ZZ9 9ZZ"| n72
    n66 -->|"1 PRSDB Square, EG1 2AA / 2 PRSDB Square, EG1 2AA and 3 more"| n67
    n66 -->|"I want to manually enter my address"| n73
    n66 -->|"Search again"| n65
    n67 -->|"Continue"| n79
    n79 -->|"Some members"| n33
    n67 -->|"Add another person / Change Person 1"| n61
    n67 -->|"Remove Person 1"| n80
    n80 --> n59
    n68 --> n28
    n69 -->|"Enter address manually"| n70
    n69 -->|"search again"| n55
    n70 --> n28
    n71 --> n67
    n72 -->|"Enter address manually"| n73
    n72 -->|"search again"| n65
    n73 --> n67
    n24 -.->|"Address already registered (not walked)"| n25
    n56 -.->|"Address already registered (not walked)"| n28
    n80 -->|"No members"| n79
    n80 -.->|"Some members (not walked)"| n67
    n66 -.->|"Address already registered (not walked)"| n67
    n9 -.->|"Address already registered (not walked)"| n10
    n78 -.->|"Some members (not walked)"| n67
    n79 -->|"No members"| n59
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
    class n11 terminal
    class n12 change
    class n13 change
    class n14 change
    class n15 change
    class n16 change
    class n17 change
    class n18 change
    class n19 change
    class n34 change
    class n35 change
    class n36 change
    class n37 change
    class n38 change
    class n39 change
    class n40 change
    class n41 change
    class n42 change
    class n43 change
    class n74 decision
    class n75 decision
    class n76 decision
    class n77 decision
    class n78 decision
    class n79 decision
    class n80 decision
```

## Pages

### How we use your data

`privacy-notice` · PrivacyNoticeStepConfig

[![v1](img/privacy-notice/v1.thumb.jpg)](img/privacy-notice/v1.jpg)

Shown on the default route


### You have not proven your identity using GOV.UK One Login

`identity-not-verified` · IdentityNotVerifiedStepConfig

[![v1](img/identity-not-verified/v1.thumb.jpg)](img/identity-not-verified/v1.jpg)

Shown on the default route


### What is your full name?

`name` · NameStepConfig

[![v1](img/name/v1.thumb.jpg)](img/name/v1.jpg)

Shown on the default route

[![v2](img/name/v2.thumb.jpg)](img/name/v2.jpg)

Shown when Check your answers: Change Name (when changing an answer)


### What is your date of birth?

`date-of-birth` · DateOfBirthStepConfig

[![v1](img/date-of-birth/v1.thumb.jpg)](img/date-of-birth/v1.jpg)

Shown on the default route

[![v2](img/date-of-birth/v2.thumb.jpg)](img/date-of-birth/v2.jpg)

Shown when Check your answers: Change Date of birth (when changing an answer)


### What is your email address?

`email` · EmailStepConfig

[![v1](img/email/v1.thumb.jpg)](img/email/v1.jpg)

Shown on the default route

[![v2](img/email/v2.thumb.jpg)](img/email/v2.jpg)

Shown when Check your answers: Change Email address (when changing an answer)


### What is your phone number?

`phone-number` · PhoneNumberStepConfig

[![v1](img/phone-number/v1.thumb.jpg)](img/phone-number/v1.jpg)

Shown on the default route

[![v2](img/phone-number/v2.thumb.jpg)](img/phone-number/v2.jpg)

Shown when Check your answers: Change Phone number (when changing an answer)


### Are you registering as an individual or an organisation?

`landlord-type` · LandlordTypeStepConfig

[![v1](img/landlord-type/v1.thumb.jpg)](img/landlord-type/v1.jpg)

Shown on the default route

[![v2](img/landlord-type/v2.thumb.jpg)](img/landlord-type/v2.jpg)

Shown when Check your answers: Change Landlord type (when changing an answer)


### Do you live in the UK?

`address-in-uk` · AddressInUkStepConfig

[![v1](img/address-in-uk/v1.thumb.jpg)](img/address-in-uk/v1.jpg)

Shown on the default route

[![v2](img/address-in-uk/v2.thumb.jpg)](img/address-in-uk/v2.jpg)

Shown when Check your answers: Change Home address (when changing an answer)


### What is your home address?

`lookup-address` · LookupAddressStepConfig

[![v1](img/lookup-address/v1.thumb.jpg)](img/lookup-address/v1.jpg)

Shown on the default route

[![v2](img/lookup-address/v2.thumb.jpg)](img/lookup-address/v2.jpg)

Shown when Check your answers: Change Home address; Do you live in the UK?: Yes (when changing an answer)


### Select your home address

`select-address` · SelectAddressStepConfig

[![v1](img/select-address/v1.thumb.jpg)](img/select-address/v1.jpg)

Shown on the default route

[![v2](img/select-address/v2.thumb.jpg)](img/select-address/v2.jpg)

Shown when Check your answers: Change Home address (when changing an answer)


### Check your answers

`check-answers` · LandlordRegistrationCyaStepConfig

[![v1](img/check-answers/v1.thumb.jpg)](img/check-answers/v1.jpg)

Shown on the default route

[![v2](img/check-answers/v2.thumb.jpg)](img/check-answers/v2.jpg)

Shown when One Login identity check: Identity verified

[![v3](img/check-answers/v3.thumb.jpg)](img/check-answers/v3.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v4](img/check-answers/v4.thumb.jpg)](img/check-answers/v4.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust

[![v5](img/check-answers/v5.thumb.jpg)](img/check-answers/v5.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation a registered charity?: No

[![v6](img/check-answers/v6.thumb.jpg)](img/check-answers/v6.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: None of these

[![v7](img/check-answers/v7.thumb.jpg)](img/check-answers/v7.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No

[![v8](img/check-answers/v8.thumb.jpg)](img/check-answers/v8.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Who do you want to provide details for?: Trustee

[![v9](img/check-answers/v9.thumb.jpg)](img/check-answers/v9.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Who do you want to provide details for?: Partner

[![v10](img/check-answers/v10.thumb.jpg)](img/check-answers/v10.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Who do you want to provide details for?: Other member of the governing body


### Registered as a landlord

`/landlord/register-as-a-landlord/confirmation`

[![v1](img/landlord_register-as-a-landlord_confirmation/v1.thumb.jpg)](img/landlord_register-as-a-landlord_confirmation/v1.jpg)

Shown on the default route

[![v2](img/landlord_register-as-a-landlord_confirmation/v2.thumb.jpg)](img/landlord_register-as-a-landlord_confirmation/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation


### What is the name of your organisation?

`organisation-name` · OrgNameStepConfig

[![v1](img/change_organisation-name/v1.thumb.jpg)](img/change_organisation-name/v1.jpg)

Shown when Check your answers: Change Landlord type; Are you registering as an individual or an organisation?: Organisation (when changing an answer)


### Does your organisation have a UK address?

`organisation-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/change_organisation-address_address-in-uk/v1.thumb.jpg)](img/change_organisation-address_address-in-uk/v1.jpg)

Shown when Check your answers: Change Landlord type (when changing an answer)


### What is your organisation’s address?

`organisation-address/lookup-address` · LookupAddressStepConfig

[![v1](img/change_organisation-address_lookup-address/v1.thumb.jpg)](img/change_organisation-address_lookup-address/v1.jpg)

Shown when Check your answers: Change Landlord type; Does your organisation have a UK address?: Yes (when changing an answer)


### What is your organisation’s address?

`organisation-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/change_organisation-address_non-uk-address/v1.thumb.jpg)](img/change_organisation-address_non-uk-address/v1.jpg)

Shown when Check your answers: Change Landlord type; Does your organisation have a UK address?: No (when changing an answer)


### Select your organisation’s address

`organisation-address/select-address` · SelectAddressStepConfig

[![v1](img/change_organisation-address_select-address/v1.thumb.jpg)](img/change_organisation-address_select-address/v1.jpg)

Shown when Check your answers: Change Landlord type (when changing an answer)


### What is your organisation’s email address?

`organisation-email` · OrgEmailStepConfig

[![v1](img/change_organisation-email/v1.thumb.jpg)](img/change_organisation-email/v1.jpg)

Shown when Check your answers: Change Landlord type (when changing an answer)


### What is your home address?

`non-uk-address` · ManualAddressStepConfig

[![v1](img/change_non-uk-address/v1.thumb.jpg)](img/change_non-uk-address/v1.jpg)

Shown when Check your answers: Change Home address; Do you live in the UK?: No (when changing an answer)


### What is your home address?

`manual-address` · ManualAddressStepConfig

[![v1](img/change_manual-address/v1.thumb.jpg)](img/change_manual-address/v1.jpg)

Shown when Check your answers: Change Home address; Select your home address: I want to manually enter my address (when changing an answer)


### Confirm your name and date of birth

`confirm-identity` · ConfirmIdentityStepConfig

[![v1](img/confirm-identity/v1.thumb.jpg)](img/confirm-identity/v1.jpg)

Shown when One Login identity check: Identity verified


### What is the name of your organisation?

`organisation-name` · OrgNameStepConfig

[![v1](img/organisation-name/v1.thumb.jpg)](img/organisation-name/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-name/v2.thumb.jpg)](img/organisation-name/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation name (when changing an answer)


### Does your organisation have a UK address?

`organisation-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/organisation-address_address-in-uk/v1.thumb.jpg)](img/organisation-address_address-in-uk/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-address_address-in-uk/v2.thumb.jpg)](img/organisation-address_address-in-uk/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation address (when changing an answer)


### What is your organisation’s address?

`organisation-address/lookup-address` · LookupAddressStepConfig

[![v1](img/organisation-address_lookup-address/v1.thumb.jpg)](img/organisation-address_lookup-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation


### Select your organisation’s address

`organisation-address/select-address` · SelectAddressStepConfig

[![v1](img/organisation-address_select-address/v1.thumb.jpg)](img/organisation-address_select-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation


### What is your organisation’s email address?

`organisation-email` · OrgEmailStepConfig

[![v1](img/organisation-email/v1.thumb.jpg)](img/organisation-email/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-email/v2.thumb.jpg)](img/organisation-email/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation email (when changing an answer)


### What is your organisation’s phone number?

`organisation-phone-number` · OrgPhoneNumberStepConfig

[![v1](img/organisation-phone-number/v1.thumb.jpg)](img/organisation-phone-number/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-phone-number/v2.thumb.jpg)](img/organisation-phone-number/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation phone number (when changing an answer)


### Select your organisation’s type

`organisation-type` · OrgTypeStepConfig

[![v1](img/organisation-type/v1.thumb.jpg)](img/organisation-type/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-type/v2.thumb.jpg)](img/organisation-type/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### Is your organisation a registered charity?

`organisation-charity` · OrgIsRegisteredCharityStepConfig

[![v1](img/organisation-charity/v1.thumb.jpg)](img/organisation-charity/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-charity/v2.thumb.jpg)](img/organisation-charity/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity (when changing an answer)


### Who is your charity registered with?

`organisation-charity-registered-with` · OrgCharityRegisteredWithStepConfig

[![v1](img/organisation-charity-registered-with/v1.thumb.jpg)](img/organisation-charity-registered-with/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-charity-registered-with/v2.thumb.jpg)](img/organisation-charity-registered-with/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity; Is your organisation a registered charity?: Yes (when changing an answer)


### What is your organisation’s charity number?

`organisation-charity-number` · OrgCharityNumberEnglandAndWalesStepConfig

[![v1](img/organisation-charity-number/v1.thumb.jpg)](img/organisation-charity-number/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-charity-number/v2.thumb.jpg)](img/organisation-charity-number/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity; Who is your charity registered with?: Charities Commission of England and Wales (when changing an answer)


### Is your organisation registered with Companies House?

`organisation-companies-house` · OrgIsRegisteredCompanyStepConfig

[![v1](img/organisation-companies-house/v1.thumb.jpg)](img/organisation-companies-house/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-companies-house/v2.thumb.jpg)](img/organisation-companies-house/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House (when changing an answer)


### What is your organisation’s company number?

`organisation-company-number` · OrgCompanyNumberStepConfig

[![v1](img/organisation-company-number/v1.thumb.jpg)](img/organisation-company-number/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-company-number/v2.thumb.jpg)](img/organisation-company-number/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Companies House number (when changing an answer)


### Who is the main contact for your organisation?

`organisation-main-contact` · OrgMainContactStepConfig

[![v1](img/organisation-main-contact/v1.thumb.jpg)](img/organisation-main-contact/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation

[![v2](img/organisation-main-contact/v2.thumb.jpg)](img/organisation-main-contact/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change (when changing an answer)


### You must provide trustee details

`organisation-type-trust-interruption` · OrgTypeTrustInterruptionStepConfig

[![v1](img/change_organisation-type-trust-interruption/v1.thumb.jpg)](img/change_organisation-type-trust-interruption/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type; Select your organisation’s type: Trust (when changing an answer)


### What is the lead trustee’s full name?

`lead-trustee-name` · LeadTrusteeNameStepConfig

[![v1](img/change_lead-trustee-name/v1.thumb.jpg)](img/change_lead-trustee-name/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### What is the lead trustee’s date of birth?

`lead-trustee-dob` · LeadTrusteeDobStepConfig

[![v1](img/change_lead-trustee-dob/v1.thumb.jpg)](img/change_lead-trustee-dob/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### What is the lead trustee’s email address?

`lead-trustee-email` · LeadTrusteeEmailStepConfig

[![v1](img/change_lead-trustee-email/v1.thumb.jpg)](img/change_lead-trustee-email/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Organisation type (when changing an answer)


### What is your organisation’s charity number?

`organisation-charity-number-northern-ireland` · OrgCharityNumberNorthernIrelandStepConfig

[![v1](img/change_organisation-charity-number-northern-ireland/v1.thumb.jpg)](img/change_organisation-charity-number-northern-ireland/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity; Who is your charity registered with?: Charities Commission of Northern Ireland (when changing an answer)


### What is your organisation’s charity number?

`organisation-charity-number-scotland` · OrgCharityNumberScotlandStepConfig

[![v1](img/change_organisation-charity-number-scotland/v1.thumb.jpg)](img/change_organisation-charity-number-scotland/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered charity; Who is your charity registered with?: Scottish Charity Regulator (when changing an answer)


### Your new answer affects other sections of your landlord record

`organisation-companies-house-interruption` · OrgCompaniesHouseInterruptionStepConfig

[![v1](img/change_organisation-companies-house-interruption/v1.thumb.jpg)](img/change_organisation-companies-house-interruption/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House; Is your organisation registered with Companies House?: No (when changing an answer)


### Who do you want to provide details for?

`organisation-governing-body-who-to-provide` · OrgGovBodyWhoToProvideStepConfig

[![v1](img/change_organisation-governing-body-who-to-provide/v1.thumb.jpg)](img/change_organisation-governing-body-who-to-provide/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House (when changing an answer)


### What is their full name?

`organisation-governing-body-member-name` · OrgGovBodyMemberNameStepConfig

[![v1](img/change_organisation-governing-body-member-name/v1.thumb.jpg)](img/change_organisation-governing-body-member-name/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House; Who do you want to provide details for?: Director (when changing an answer)


### What is their date of birth?

`organisation-governing-body-member-dob` · OrgGovBodyMemberDobStepConfig

[![v1](img/change_organisation-governing-body-member-dob/v1.thumb.jpg)](img/change_organisation-governing-body-member-dob/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Check your answers: Change Registered with Companies House (when changing an answer)


### What is your home address?

`non-uk-address` · ManualAddressStepConfig

[![v1](img/non-uk-address/v1.thumb.jpg)](img/non-uk-address/v1.jpg)

Shown when Do you live in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`no-address-found` · NoAddressFoundStepConfig

[![v1](img/no-address-found/v1.thumb.jpg)](img/no-address-found/v1.jpg)

Shown when What is your home address?: Postcode: ZZ9 9ZZ


### What is your home address?

`manual-address` · ManualAddressStepConfig

[![v1](img/manual-address/v1.thumb.jpg)](img/manual-address/v1.jpg)

Shown when What is your home address?: Postcode: ZZ9 9ZZ


### What is your organisation’s address?

`organisation-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/organisation-address_non-uk-address/v1.thumb.jpg)](img/organisation-address_non-uk-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Does your organisation have a UK address?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`organisation-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/organisation-address_no-address-found/v1.thumb.jpg)](img/organisation-address_no-address-found/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; What is your organisation’s address?: Postcode: ZZ9 9ZZ


### What is your organisation’s address?

`organisation-address/manual-address` · ManualAddressStepConfig

[![v1](img/organisation-address_manual-address/v1.thumb.jpg)](img/organisation-address_manual-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; What is your organisation’s address?: Postcode: ZZ9 9ZZ


### What is the lead trustee’s full name?

`lead-trustee-name` · LeadTrusteeNameStepConfig

[![v1](img/lead-trustee-name/v1.thumb.jpg)](img/lead-trustee-name/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust

[![v2](img/lead-trustee-name/v2.thumb.jpg)](img/lead-trustee-name/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; Check your answers: Change (when changing an answer)


### What is the lead trustee’s date of birth?

`lead-trustee-dob` · LeadTrusteeDobStepConfig

[![v1](img/lead-trustee-dob/v1.thumb.jpg)](img/lead-trustee-dob/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s email address?

`lead-trustee-email` · LeadTrusteeEmailStepConfig

[![v1](img/lead-trustee-email/v1.thumb.jpg)](img/lead-trustee-email/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s phone number?

`lead-trustee-phone` · LeadTrusteePhoneStepConfig

[![v1](img/lead-trustee-phone/v1.thumb.jpg)](img/lead-trustee-phone/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### Does the lead trustee have a contact address in the UK?

`lead-trustee-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/lead-trustee-address_address-in-uk/v1.thumb.jpg)](img/lead-trustee-address_address-in-uk/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is the lead trustee’s contact address?

`lead-trustee-address/lookup-address` · LookupAddressStepConfig

[![v1](img/lead-trustee-address_lookup-address/v1.thumb.jpg)](img/lead-trustee-address_lookup-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### Select the lead trustee’s contact address

`lead-trustee-address/select-address` · SelectAddressStepConfig

[![v1](img/lead-trustee-address_select-address/v1.thumb.jpg)](img/lead-trustee-address_select-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust


### What is your organisation’s charity number?

`organisation-charity-number-northern-ireland` · OrgCharityNumberNorthernIrelandStepConfig

[![v1](img/organisation-charity-number-northern-ireland/v1.thumb.jpg)](img/organisation-charity-number-northern-ireland/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: Charities Commission of Northern Ireland

[![v2](img/organisation-charity-number-northern-ireland/v2.thumb.jpg)](img/organisation-charity-number-northern-ireland/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: Charities Commission of Northern Ireland; Check your answers: Change Charity number (when changing an answer)


### What is your organisation’s charity number?

`organisation-charity-number-scotland` · OrgCharityNumberScotlandStepConfig

[![v1](img/organisation-charity-number-scotland/v1.thumb.jpg)](img/organisation-charity-number-scotland/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: Scottish Charity Regulator

[![v2](img/organisation-charity-number-scotland/v2.thumb.jpg)](img/organisation-charity-number-scotland/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Who is your charity registered with?: Scottish Charity Regulator; Check your answers: Change Charity number (when changing an answer)


### Providing details about your organisation’s governing body

`organisation-governing-body-details` · OrgGovBodyDetailsStepConfig

[![v1](img/organisation-governing-body-details/v1.thumb.jpg)](img/organisation-governing-body-details/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No

[![v2](img/organisation-governing-body-details/v2.thumb.jpg)](img/organisation-governing-body-details/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Check your answers: Change; You’ve added 1 person: Remove Person 1 (when changing an answer)


### You need to provide more information to register

`organisation-governing-body-must-provide-info` · OrgGovBodyMustProvideInfoStepConfig

[![v1](img/organisation-governing-body-must-provide-info/v1.thumb.jpg)](img/organisation-governing-body-must-provide-info/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Providing details about your organisation’s governing body: I do not have these details

[![v2](img/organisation-governing-body-must-provide-info/v2.thumb.jpg)](img/organisation-governing-body-must-provide-info/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Check your answers: Change; Providing details about your organisation’s governing body: I do not have these details (when changing an answer)


### Who do you want to provide details for?

`organisation-governing-body-who-to-provide` · OrgGovBodyWhoToProvideStepConfig

[![v1](img/organisation-governing-body-who-to-provide/v1.thumb.jpg)](img/organisation-governing-body-who-to-provide/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No

[![v2](img/organisation-governing-body-who-to-provide/v2.thumb.jpg)](img/organisation-governing-body-who-to-provide/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Check your answers: Change; You’ve added 1 person: Add another person (when changing an answer)


### What is their full name?

`organisation-governing-body-member-name` · OrgGovBodyMemberNameStepConfig

[![v1](img/organisation-governing-body-member-name/v1.thumb.jpg)](img/organisation-governing-body-member-name/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### What is their date of birth?

`organisation-governing-body-member-dob` · OrgGovBodyMemberDobStepConfig

[![v1](img/organisation-governing-body-member-dob/v1.thumb.jpg)](img/organisation-governing-body-member-dob/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### Do they have a contact address in the UK?

`organisation-governing-body-member-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/organisation-governing-body-member-address_address-in-uk/v1.thumb.jpg)](img/organisation-governing-body-member-address_address-in-uk/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### What is their contact address?

`organisation-governing-body-member-address/lookup-address` · LookupAddressStepConfig

[![v1](img/organisation-governing-body-member-address_lookup-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_lookup-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### Select their contact address

`organisation-governing-body-member-address/select-address` · SelectAddressStepConfig

[![v1](img/organisation-governing-body-member-address_select-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_select-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No


### You’ve added 1 person

`organisation-governing-body-member-list` · OrgGovBodyMemberListStepConfig

[![v1](img/organisation-governing-body-member-list/v1.thumb.jpg)](img/organisation-governing-body-member-list/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No

[![v2](img/organisation-governing-body-member-list/v2.thumb.jpg)](img/organisation-governing-body-member-list/v2.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Check your answers: Change (when changing an answer)


### What is the lead trustee’s contact address?

`lead-trustee-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/lead-trustee-address_non-uk-address/v1.thumb.jpg)](img/lead-trustee-address_non-uk-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; Does the lead trustee have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`lead-trustee-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/lead-trustee-address_no-address-found/v1.thumb.jpg)](img/lead-trustee-address_no-address-found/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; What is the lead trustee’s contact address?: Postcode: ZZ9 9ZZ


### What is the lead trustee’s contact address?

`lead-trustee-address/manual-address` · ManualAddressStepConfig

[![v1](img/lead-trustee-address_manual-address/v1.thumb.jpg)](img/lead-trustee-address_manual-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Select your organisation’s type: Trust; What is the lead trustee’s contact address?: Postcode: ZZ9 9ZZ


### What is their contact address?

`organisation-governing-body-member-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/organisation-governing-body-member-address_non-uk-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_non-uk-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; Do they have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and 1

`organisation-governing-body-member-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/organisation-governing-body-member-address_no-address-found/v1.thumb.jpg)](img/organisation-governing-body-member-address_no-address-found/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; What is their contact address?: Postcode: ZZ9 9ZZ


### What is their contact address?

`organisation-governing-body-member-address/manual-address` · ManualAddressStepConfig

[![v1](img/organisation-governing-body-member-address_manual-address/v1.thumb.jpg)](img/organisation-governing-body-member-address_manual-address/v1.jpg)

Shown when Are you registering as an individual or an organisation?: Organisation; Is your organisation registered with Companies House?: No; What is their contact address?: Postcode: ZZ9 9ZZ

