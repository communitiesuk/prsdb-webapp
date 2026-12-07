# Reactivate a property journey map

Generated 2026-12-07T17:11:10.579193500Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c0["Tell us if this property needs a licence"]
        subgraph c1["Licensing"]
            n1["Which licence does this property have? (2 variants)"]
            n2["What is your selective licence number? (2 variants)"]
            n42["What is your HMO mandatory licence number? (2 variants)"]
            n43["What is your HMO additional licence number? (2 variants)"]
            n84["Provide licensing later"]
        end
    end
    subgraph c2["Gas safety certificate"]
        subgraph c3["Gas safety"]
            subgraph c4["Gas safety details"]
                n3["Does the property have a gas supply or any gas appliances? (2 variants)"]
                n4["Do you have a gas safety certificate for this property? (2 variants)"]
                n5["When was this certificate issued? (2 variants)"]
                n6["Upload the gas safety certificate (2 variants)"]
                n7["You’ve uploaded 1 file (6 variants)"]
                n44["You must get a valid gas safety certificate for this property"]
                n46["This gas safety certificate has expired"]
                n47["Are you sure you want to remove validFile.png?"]
                n73{"Has any in collection"}
                n85["Provide gas cert later"]
            end
            n8["Gas safety certificate (3 variants)"]
        end
    end
    subgraph c5["Electrical safety certificate"]
        subgraph c6["Electrical safety"]
            subgraph c7["Electrical safety details"]
                n9["Which electrical safety certificate do you have for this property? (2 variants)"]
                n10["What’s the issue date on the Electrical Installation Certificate (EIC)? (2 variants)"]
                n11["Upload the Electrical Installation Certificate (EIC) (2 variants)"]
                n12["You’ve uploaded 1 file (8 variants)"]
                n48["What’s the expiry date on the Electrical Installation Condition Report? (2 variants)"]
                n49["Upload the Electrical Installation Condition Report (EICR)"]
                n50["You’ve uploaded 1 file (6 variants)"]
                n51["You must get a valid electrical safety certificate for this property"]
                n52["You need a different electrical safety certificate"]
                n53["Are you sure you want to remove validFile.png?"]
                n54["Are you sure you want to remove validFile.png?"]
                n66["This electrical safety certificate has expired"]
                n74{"Has any in collection"}
                n80{"Has any in collection"}
                n81{"Has any in collection"}
                n86["Provide electrical cert later"]
            end
            n13["Electrical safety certificate (3 variants)"]
        end
    end
    subgraph c8["Energy performance certificate (EPC)"]
        subgraph c9["Epc"]
            subgraph c10["Epc details"]
                n14["Do you have an EPC for this property? (2 variants)"]
                n15["What is your EPC’s certificate number? (2 variants)"]
                n16["Confirm your EPC (2 variants)"]
                n55["Check this EPC"]
                n56["Confirm when the current tenancy began (2 variants)"]
                n58["You need a registered energy efficiency exemption to let this property (2 variants)"]
                n59["Which energy efficiency exemption did you register for this property? (2 variants)"]
                n61["Is an EPC required to let this property? (2 variants)"]
                n62["Your property is missing an EPC"]
                n63["We could not find your EPC"]
                n64["There’s a newer EPC for this property"]
                n65["This property’s EPC has expired"]
                n67["This property does not meet energy efficiency requirements for letting"]
                n68["Why does this property not need an EPC to be let? (2 variants)"]
                n75{"Epc lookup by uprn"}
                n76{"Epc age check"}
                n77{"Epc energy rating check"}
                n82{"Property occupied check"}
                n87["Provide epc later"]
            end
            n17["Energy performance certificate (EPC) (7 variants)"]
        end
    end
    subgraph c11["Tenancy details"]
        subgraph c12["Tenancy details"]
            subgraph c13["Households and tenants"]
                n18["Number of households (2 variants)"]
                n19["How many people live here in total? (2 variants)"]
                n88["Provide tenancy details later"]
            end
            subgraph c14["Rent includes bills"]
                n20["Does the rent include any bills? (2 variants)"]
                n21["Which bills are included? (2 variants)"]
            end
            subgraph c15["Rent frequency and amount"]
                n23["How often do you charge rent? (2 variants)"]
                n24["Rent charged each month (5 variants)"]
            end
            n22["How is the property furnished? (2 variants)"]
        end
    end
    subgraph c16["Payment"]
        n69["Property fee"]
        n70["Your payment has been declined (2 variants)"]
        n71["Your payment is processing"]
        n83{"Payment status check"}
    end
    subgraph c17["Changing answers"]
        n27["What is your HMO mandatory licence number?"]
        n28["What is your HMO additional licence number?"]
        n29["You must get a valid gas safety certificate for this property"]
        n30["Are you sure you want to remove validFile.png?"]
        n31["What’s the expiry date on the Electrical Installation Condition Report?"]
        n32["You must get a valid electrical safety certificate for this property"]
        n33["Upload the Electrical Installation Condition Report (EICR)"]
        n34["Are you sure you want to remove validFile.png?"]
        n35["You’ve uploaded 1 file"]
        n36["You’ve uploaded 2 files"]
        n37["Are you sure you want to remove validFile.png?"]
        n38["Is an EPC required to let this property?"]
        n39["Your property is missing an EPC"]
        n40["Why does this property not need an EPC to be let?"]
        n41["Rent charged every 4 weeks (3 variants)"]
        n57["This property’s EPC has expired"]
        n60["This property does not meet energy efficiency requirements for letting"]
    end
    n0["Reactivate your property"]
    n25["Check your answers for: Inactive House, PRSDB Road, IN1 1AA (12 variants)"]
    n26(["Property reactivated (2 variants)"])
    n45["Confirm missing compliance certificates (3 variants)"]
    n72["There is an active registration for this property"]
    n78{"Has missing compliance"}
    n79{"Reactivation route"}
    journeyStart -->|"Reactivate this property"| n0
    n0 -->|"Continue"| n1
    n1 -->|"Selective licence, Continue"| n2
    n1 -->|"House in Multiple Occupation (HMO) mandatory licence, Continue"| n42
    n1 -->|"House in Multiple Occupation (HMO) additional licence, Continue"| n43
    n1 -->|"This property does not need a licence, Continue"| n3
    n2 --> n3
    n3 -->|"Yes, Continue"| n4
    n3 -->|"No, Continue"| n8
    n4 -->|"Yes, Continue"| n5
    n4 -->|"No, Continue"| n44
    n5 -->|"Continue"| n73
    n73 -->|"No members"| n6
    n5 -->|"Date: 7 December 2027"| n46
    n6 --> n7
    n7 -->|"Continue"| n8
    n7 -->|"Upload another file"| n6
    n7 -->|"Remove validFile.png"| n47
    n8 -->|"Continue"| n9
    n8 -->|"Change Does the property have a gas supply or any gas appliances?"| n3
    n8 -->|"Change Do you have a valid gas safety certificate for this property?"| n4
    n8 -->|"Change Issue date"| n5
    n8 -->|"Change Your certificate"| n7
    n9 -->|"Electrical Installation Certificate (EIC), Continue"| n10
    n9 -->|"Electrical Installation Condition Report (EICR), Continue"| n48
    n9 -->|"None of the above, Continue"| n51
    n10 -->|"Continue"| n74
    n74 -->|"No members"| n11
    n10 -->|"Date: 7 December 2015"| n52
    n11 --> n12
    n12 -->|"Continue"| n13
    n12 -->|"Upload another file"| n11
    n12 -->|"Remove validFile.png"| n53
    n13 -->|"Continue"| n75
    n75 -->|"Not found"| n14
    n13 -->|"Change Which electrical safety certificate do you have for this property?"| n9
    n13 -->|"Change Issue date"| n10
    n13 -->|"Change Your certificate"| n12
    n75 -->|"Epc found"| n55
    n14 -->|"Yes, Continue"| n15
    n14 -->|"No (for example, the property does not require an EPC to be let), Continue"| n61
    n15 -->|"Search"| n16
    n15 -->|"Search"| n63
    n15 -->|"Search"| n64
    n16 -->|"Yes"| n76
    n76 -->|"Epc 10 years or newer"| n77
    n77 -->|"Epc meets energy requirements"| n17
    n16 -->|"No, search again"| n15
    n17 -->|"Continue"| n18
    n17 -->|"Change"| n75
    n18 --> n19
    n19 --> n20
    n20 -->|"Yes"| n21
    n20 -->|"No"| n22
    n21 --> n22
    n22 --> n23
    n23 --> n24
    n24 --> n25
    n25 --> n78
    n78 -->|"Unoccupied or valid certificates or delegated"| n79
    n79 -->|"Free"| n26
    n1 -.->|"House in Multiple Occupation (HMO) mandatory licence, Continue"| n27
    n1 -.->|"House in Multiple Occupation (HMO) additional licence, Continue"| n28
    n27 -.->|"Continue"| n25
    n28 -.->|"Continue"| n25
    n4 -.->|"No, Continue"| n29
    n29 -.->|"Continue without a valid gas safety certificate"| n25
    n7 -.->|"Remove validFile.png"| n30
    n9 -.->|"Electrical Installation Condition Report (EICR), Continue"| n31
    n9 -.->|"None of the above, Continue"| n32
    n31 -.->|"Continue"| n80
    n80 -.->|"No members"| n33
    n32 -.->|"Continue without a valid electrical safety certificate"| n25
    n12 -.->|"Remove validFile.png"| n34
    n33 -.->|"Upload a file"| n35
    n11 -.->|"Upload a file"| n36
    n34 -.->|"Yes"| n11
    n34 -.->|"No / Cancel"| n12
    n35 -.->|"Continue"| n25
    n35 -.->|"Upload another file"| n33
    n35 -.->|"Remove validFile.png"| n37
    n14 -.->|"No (for example, the property does not require an EPC to be let), Continue"| n38
    n38 -.->|"Yes"| n39
    n38 -.->|"No"| n40
    n39 -.->|"Continue anyway"| n25
    n40 -.->|"It has protected architectural or historical merit / It’s smaller than 50 metres squared and 3 more"| n25
    n23 -.->|"Every 4 weeks / Weekly / Other"| n41
    n42 --> n3
    n43 --> n3
    n44 --> n8
    n78 -->|"Occupied and has invalid certificates"| n45
    n45 -->|"Yes (at risk of prosecution or fine)"| n79
    n45 -->|"No, go back"| n25
    n46 -->|"Continue without a valid gas safety certificate"| n8
    n46 -->|"Change the issue date"| n5
    n47 -->|"Yes"| n6
    n47 -->|"No / Cancel / Yes"| n7
    n5 -->|"Continue"| n7
    n48 -->|"Continue"| n81
    n81 -->|"No members"| n49
    n48 -->|"Date: 7 November 2026"| n66
    n49 --> n50
    n50 -->|"Continue"| n13
    n50 -->|"Upload another file"| n49
    n50 -->|"Remove validFile.png"| n54
    n13 -->|"Change Expiry date"| n48
    n13 -->|"Change Your certificate"| n50
    n51 --> n13
    n52 -->|"Continue without a valid electrical safety certificate"| n13
    n52 -->|"Change the issue date"| n10
    n53 -->|"Yes"| n11
    n53 -->|"No / Cancel / Yes"| n12
    n54 -->|"Yes"| n49
    n54 -->|"No / Cancel / Yes"| n50
    n10 -->|"Continue"| n12
    n55 -->|"Yes"| n76
    n55 -->|"No (use a different EPC or the property does not need one)"| n14
    n76 -->|"Epc older than 10 years"| n82
    n82 -->|"Yes"| n56
    n56 -->|"Yes"| n77
    n56 -->|"No"| n65
    n17 -->|"Change Was the EPC still in date when the current tenancy began?"| n56
    n56 -.->|"No"| n57
    n57 -.->|"Continue anyway"| n25
    n77 -->|"Epc low energy rating"| n58
    n58 -->|"Yes"| n59
    n58 -->|"No"| n67
    n59 --> n17
    n17 -->|"Change Do you have a registered energy efficiency exemption for this property?"| n58
    n17 -->|"Change Registered exemption"| n59
    n58 -.->|"No"| n60
    n60 -.->|"Continue anyway"| n25
    n61 -->|"Yes"| n62
    n61 -->|"No"| n68
    n62 --> n17
    n17 -->|"Change Is an EPC required to let this property?"| n61
    n63 -->|"I do not have an EPC for this property"| n61
    n63 -->|"search again"| n15
    n64 -->|"Continue with most recent EPC"| n76
    n64 -->|"Search by certificate number again"| n15
    n65 --> n17
    n66 -->|"Continue without a valid electrical safety certificate"| n13
    n66 -->|"Change the expiry date"| n48
    n48 -->|"Continue"| n50
    n67 --> n17
    n68 --> n17
    n17 -->|"Change Why does this property not need an EPC?"| n68
    n79 -->|"Payment required"| n69
    n69 -->|"Go to payment"| n26
    n69 -->|"Go to payment"| n71
    n69 -->|"Go to payment"| n83
    n83 -->|"Failure / Not completed"| n70
    n71 -->|"Check payment status"| n71
    n0 -->|"Continue"| n72
    n1 -.->|"Provide later (not walked)"| n84
    n3 -.->|"Provide later (not walked)"| n85
    n85 -.->|"Complete (not walked)"| n8
    n9 -.->|"Provide this later (not walked)"| n86
    n86 -.->|"Complete (not walked)"| n13
    n14 -.->|"Provide later (not walked)"| n87
    n87 -.->|"Complete (not walked)"| n17
    n18 -.->|"Provide this later (not walked)"| n88
    n71 -->|"Complete"| n83
    n73 -->|"Some members"| n7
    n74 -->|"Some members"| n12
    n81 -.->|"No members (not walked)"| n49
    n81 -.->|"Some members (not walked)"| n50
    n82 -.->|"No (not walked)"| n65
    n83 -->|"In progress"| n71
    n83 -.->|"Quote expired (not walked)"| n69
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
    class n26 terminal
    class n27 change
    class n28 change
    class n29 change
    class n30 change
    class n31 change
    class n32 change
    class n33 change
    class n34 change
    class n35 change
    class n36 change
    class n37 change
    class n38 change
    class n39 change
    class n40 change
    class n41 change
    class n57 change
    class n60 change
    class n73 decision
    class n74 decision
    class n75 decision
    class n76 decision
    class n77 decision
    class n78 decision
    class n79 decision
    class n80 decision
    class n81 decision
    class n82 decision
    class n83 decision
    class n84 gap
    class n85 gap
    class n86 gap
    class n87 gap
    class n88 gap
```

## Pages

### Reactivate your property

`info` · ReactivationInfoStepConfig

[![v1](img/info/v1.thumb.jpg)](img/info/v1.jpg)

Shown on the default route


### Which licence does this property have?

`licensing-type` · LicensingTypeStepConfig

[![v1](img/licensing-type/v1.thumb.jpg)](img/licensing-type/v1.jpg)

Shown on the default route

[![v2](img/licensing-type/v2.thumb.jpg)](img/licensing-type/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Licensing type (when changing an answer)


### What is your selective licence number?

`selective-licence` · SelectiveLicenceStepConfig

[![v1](img/selective-licence/v1.thumb.jpg)](img/selective-licence/v1.jpg)

Shown on the default route

[![v2](img/selective-licence/v2.thumb.jpg)](img/selective-licence/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Licensing type; Which licence does this property have?: Selective licence, Continue (when changing an answer)


### Does the property have a gas supply or any gas appliances?

`has-gas-supply` · HasGasSupplyStepConfig

[![v1](img/has-gas-supply/v1.thumb.jpg)](img/has-gas-supply/v1.jpg)

Shown on the default route

[![v2](img/has-gas-supply/v2.thumb.jpg)](img/has-gas-supply/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances? (when changing an answer)


### Do you have a gas safety certificate for this property?

`has-gas-safety` · HasGasCertStepConfig

[![v1](img/has-gas-safety/v1.thumb.jpg)](img/has-gas-safety/v1.jpg)

Shown on the default route

[![v2](img/has-gas-safety/v2.thumb.jpg)](img/has-gas-safety/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances?; Does the property have a gas supply or any gas appliances?: Yes, Continue (when changing an answer)


### When was this certificate issued?

`gas-safety-certificate-issue-date` · GasCertIssueDateStepConfig

[![v1](img/gas-safety-certificate-issue-date/v1.thumb.jpg)](img/gas-safety-certificate-issue-date/v1.jpg)

Shown on the default route

[![v2](img/gas-safety-certificate-issue-date/v2.thumb.jpg)](img/gas-safety-certificate-issue-date/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances?; Do you have a gas safety certificate for this property?: Yes, Continue (when changing an answer)


### Upload the gas safety certificate

`gas-safety-certificate-file-upload` · UploadGasCertStepConfig

[![v1](img/gas-safety-certificate-file-upload/v1.thumb.jpg)](img/gas-safety-certificate-file-upload/v1.jpg)

Shown on the default route

[![v2](img/gas-safety-certificate-file-upload/v2.thumb.jpg)](img/gas-safety-certificate-file-upload/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances?; You’ve uploaded 1 file: Upload another file (when changing an answer)


### You’ve uploaded 1 file

`check-gas-safety-certificate-uploads` · CheckGasCertUploadsStepConfig

[![v1](img/check-gas-safety-certificate-uploads/v1.thumb.jpg)](img/check-gas-safety-certificate-uploads/v1.jpg)

Shown on the default route

[![v2](img/check-gas-safety-certificate-uploads/v2.thumb.jpg)](img/check-gas-safety-certificate-uploads/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances? (when changing an answer)

[![v3](img/check-gas-safety-certificate-uploads/v3.thumb.jpg)](img/check-gas-safety-certificate-uploads/v3.jpg)

Shown when You’ve uploaded 1 file: Upload another file

[![v4](img/check-gas-safety-certificate-uploads/v4.thumb.jpg)](img/check-gas-safety-certificate-uploads/v4.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png

[![v5](img/check-gas-safety-certificate-uploads/v5.thumb.jpg)](img/check-gas-safety-certificate-uploads/v5.jpg)

Shown when You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Upload another file

[![v6](img/check-gas-safety-certificate-uploads/v6.thumb.jpg)](img/check-gas-safety-certificate-uploads/v6.jpg)

Shown when You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Remove validFile.png


### Gas safety certificate

`check-gas-safety-answers` · CheckGasSafetyAnswersStepConfig

[![v1](img/check-gas-safety-answers/v1.thumb.jpg)](img/check-gas-safety-answers/v1.jpg)

Shown on the default route

[![v2](img/check-gas-safety-answers/v2.thumb.jpg)](img/check-gas-safety-answers/v2.jpg)

Shown when Does the property have a gas supply or any gas appliances?: No, Continue

[![v3](img/check-gas-safety-answers/v3.thumb.jpg)](img/check-gas-safety-answers/v3.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Continue


### Which electrical safety certificate do you have for this property?

`has-electrical-safety` · HasElectricalCertStepConfig

[![v1](img/has-electrical-safety/v1.thumb.jpg)](img/has-electrical-safety/v1.jpg)

Shown on the default route

[![v2](img/has-electrical-safety/v2.thumb.jpg)](img/has-electrical-safety/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### What’s the issue date on the Electrical Installation Certificate (EIC)?

`eic-issue-date` · EicIssueDateStepConfig

[![v1](img/eic-issue-date/v1.thumb.jpg)](img/eic-issue-date/v1.jpg)

Shown on the default route

[![v2](img/eic-issue-date/v2.thumb.jpg)](img/eic-issue-date/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: Electrical Installation Certificate (EIC), Continue (when changing an answer)


### Upload the Electrical Installation Certificate (EIC)

`eic-file-upload` · UploadEicStepConfig

[![v1](img/eic-file-upload/v1.thumb.jpg)](img/eic-file-upload/v1.jpg)

Shown on the default route

[![v2](img/eic-file-upload/v2.thumb.jpg)](img/eic-file-upload/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; You’ve uploaded 1 file: Upload another file (when changing an answer)


### You’ve uploaded 1 file

`check-eic-uploads` · CheckEicUploadsStepConfig

[![v1](img/check-eic-uploads/v1.thumb.jpg)](img/check-eic-uploads/v1.jpg)

Shown on the default route

[![v2](img/check-eic-uploads/v2.thumb.jpg)](img/check-eic-uploads/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property? (when changing an answer)

[![v3](img/check-eic-uploads/v3.thumb.jpg)](img/check-eic-uploads/v3.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; Are you sure you want to remove validFile.png?: No (when changing an answer)

[![v4](img/check-eic-uploads/v4.thumb.jpg)](img/check-eic-uploads/v4.jpg)

Shown when You’ve uploaded 1 file: Upload another file

[![v5](img/check-eic-uploads/v5.thumb.jpg)](img/check-eic-uploads/v5.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png

[![v6](img/check-eic-uploads/v6.thumb.jpg)](img/check-eic-uploads/v6.jpg)

Shown when You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Upload another file

[![v7](img/check-eic-uploads/v7.thumb.jpg)](img/check-eic-uploads/v7.jpg)

Shown when You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Remove validFile.png

[![v8](img/check-eic-uploads/v8.thumb.jpg)](img/check-eic-uploads/v8.jpg)

Shown when Starting point: Payment is due; You’ve uploaded 1 file: Upload another file


### Electrical safety certificate

`check-electrical-safety-answers` · CheckElectricalSafetyAnswersStepConfig

[![v1](img/check-electrical-safety-answers/v1.thumb.jpg)](img/check-electrical-safety-answers/v1.jpg)

Shown on the default route

[![v2](img/check-electrical-safety-answers/v2.thumb.jpg)](img/check-electrical-safety-answers/v2.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue

[![v3](img/check-electrical-safety-answers/v3.thumb.jpg)](img/check-electrical-safety-answers/v3.jpg)

Shown when Which electrical safety certificate do you have for this property?: None of the above, Continue


### Do you have an EPC for this property?

`has-epc` · HasEpcStepConfig

[![v1](img/has-epc/v1.thumb.jpg)](img/has-epc/v1.jpg)

Shown on the default route

[![v2](img/has-epc/v2.thumb.jpg)](img/has-epc/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change (when changing an answer)


### What is your EPC’s certificate number?

`find-your-epc` · FindYourEpcStepConfig

[![v1](img/find-your-epc/v1.thumb.jpg)](img/find-your-epc/v1.jpg)

Shown on the default route

[![v2](img/find-your-epc/v2.thumb.jpg)](img/find-your-epc/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change; Do you have an EPC for this property?: Yes, Continue (when changing an answer)


### Confirm your EPC

`confirm-epc-details` · ConfirmEpcDetailsRetrievedByCertificateNumberStepConfig

[![v1](img/confirm-epc-details/v1.thumb.jpg)](img/confirm-epc-details/v1.jpg)

Shown on the default route

[![v2](img/confirm-epc-details/v2.thumb.jpg)](img/confirm-epc-details/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change (when changing an answer)


### Energy performance certificate (EPC)

`check-epc-answers` · CheckEpcAnswersStepConfig

[![v1](img/check-epc-answers/v1.thumb.jpg)](img/check-epc-answers/v1.jpg)

Shown on the default route

[![v2](img/check-epc-answers/v2.thumb.jpg)](img/check-epc-answers/v2.jpg)

Shown when EPC register search by address: Expired EPC found

[![v3](img/check-epc-answers/v3.thumb.jpg)](img/check-epc-answers/v3.jpg)

Shown when EPC register search by address: Low rated EPC found

[![v4](img/check-epc-answers/v4.thumb.jpg)](img/check-epc-answers/v4.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue

[![v5](img/check-epc-answers/v5.thumb.jpg)](img/check-epc-answers/v5.jpg)

Shown when EPC register search by address: Expired EPC found

[![v6](img/check-epc-answers/v6.thumb.jpg)](img/check-epc-answers/v6.jpg)

Shown when EPC register search by address: Low rated EPC found; You need a registered energy efficiency exemption to let this property: No

[![v7](img/check-epc-answers/v7.thumb.jpg)](img/check-epc-answers/v7.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue; Is an EPC required to let this property?: No


### Number of households

`number-of-households` · HouseholdStepConfig

[![v1](img/number-of-households/v1.thumb.jpg)](img/number-of-households/v1.jpg)

Shown on the default route

[![v2](img/number-of-households/v2.thumb.jpg)](img/number-of-households/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Number of households (when changing an answer)


### How many people live here in total?

`number-of-people` · TenantsStepConfig

[![v1](img/number-of-people/v1.thumb.jpg)](img/number-of-people/v1.jpg)

Shown on the default route

[![v2](img/number-of-people/v2.thumb.jpg)](img/number-of-people/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Number of households (when changing an answer)


### Does the rent include any bills?

`rent-includes-bills` · RentIncludesBillsStepConfig

[![v1](img/rent-includes-bills/v1.thumb.jpg)](img/rent-includes-bills/v1.jpg)

Shown on the default route

[![v2](img/rent-includes-bills/v2.thumb.jpg)](img/rent-includes-bills/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Rent includes bills (when changing an answer)


### Which bills are included?

`bills-included` · BillsIncludedStepConfig

[![v1](img/bills-included/v1.thumb.jpg)](img/bills-included/v1.jpg)

Shown on the default route

[![v2](img/bills-included/v2.thumb.jpg)](img/bills-included/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Rent includes bills; Does the rent include any bills?: Yes (when changing an answer)


### How is the property furnished?

`property-furnished` · FurnishedStatusStepConfig

[![v1](img/property-furnished/v1.thumb.jpg)](img/property-furnished/v1.jpg)

Shown on the default route

[![v2](img/property-furnished/v2.thumb.jpg)](img/property-furnished/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Furniture provided (when changing an answer)


### How often do you charge rent?

`rent-frequency` · RentFrequencyStepConfig

[![v1](img/rent-frequency/v1.thumb.jpg)](img/rent-frequency/v1.jpg)

Shown on the default route

[![v2](img/rent-frequency/v2.thumb.jpg)](img/rent-frequency/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change When rent is paid (when changing an answer)


### Rent charged each month

`rent-amount` · RentAmountStepConfig

[![v1](img/rent-amount/v1.thumb.jpg)](img/rent-amount/v1.jpg)

Shown on the default route

[![v2](img/rent-amount/v2.thumb.jpg)](img/rent-amount/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change When rent is paid; How often do you charge rent?: Monthly (when changing an answer)

[![v3](img/rent-amount/v3.thumb.jpg)](img/rent-amount/v3.jpg)

Shown when How often do you charge rent?: Every 4 weeks

[![v4](img/rent-amount/v4.thumb.jpg)](img/rent-amount/v4.jpg)

Shown when How often do you charge rent?: Weekly

[![v5](img/rent-amount/v5.thumb.jpg)](img/rent-amount/v5.jpg)

Shown when How often do you charge rent?: Other


### Check your answers for: Inactive House, PRSDB Road, IN1 1AA

`check-answers` · ReactivationCheckAnswersStepConfig

[![v1](img/check-answers/v1.thumb.jpg)](img/check-answers/v1.jpg)

Shown on the default route

[![v2](img/check-answers/v2.thumb.jpg)](img/check-answers/v2.jpg)

Shown when Which licence does this property have?: This property does not need a licence, Continue

[![v3](img/check-answers/v3.thumb.jpg)](img/check-answers/v3.jpg)

Shown when Does the property have a gas supply or any gas appliances?: No, Continue

[![v4](img/check-answers/v4.thumb.jpg)](img/check-answers/v4.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Continue

[![v5](img/check-answers/v5.thumb.jpg)](img/check-answers/v5.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue

[![v6](img/check-answers/v6.thumb.jpg)](img/check-answers/v6.jpg)

Shown when Which electrical safety certificate do you have for this property?: None of the above, Continue

[![v7](img/check-answers/v7.thumb.jpg)](img/check-answers/v7.jpg)

Shown when EPC register search by address: Expired EPC found

[![v8](img/check-answers/v8.thumb.jpg)](img/check-answers/v8.jpg)

Shown when EPC register search by address: Low rated EPC found

[![v9](img/check-answers/v9.thumb.jpg)](img/check-answers/v9.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue

[![v10](img/check-answers/v10.thumb.jpg)](img/check-answers/v10.jpg)

Shown when EPC register search by address: Expired EPC found

[![v11](img/check-answers/v11.thumb.jpg)](img/check-answers/v11.jpg)

Shown when Does the rent include any bills?: No

[![v12](img/check-answers/v12.thumb.jpg)](img/check-answers/v12.jpg)

Shown when EPC register search by address: Low rated EPC found; You need a registered energy efficiency exemption to let this property: No


### Property reactivated

`/landlord/reactivate-property/52/confirmation`

[![v1](img/landlord_reactivate-property_52_confirmation/v1.thumb.jpg)](img/landlord_reactivate-property_52_confirmation/v1.jpg)

Shown on the default route

[![v2](img/landlord_reactivate-property_52_confirmation/v2.thumb.jpg)](img/landlord_reactivate-property_52_confirmation/v2.jpg)

Shown when Starting point: Payment is due


### What is your HMO mandatory licence number?

`hmo-mandatory-licence` · HmoMandatoryLicenceStepConfig

[![v1](img/change_hmo-mandatory-licence/v1.thumb.jpg)](img/change_hmo-mandatory-licence/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Licensing type; Which licence does this property have?: House in Multiple Occupation (HMO) mandatory licence, Continue (when changing an answer)


### What is your HMO additional licence number?

`hmo-additional-licence` · HmoAdditionalLicenceStepConfig

[![v1](img/change_hmo-additional-licence/v1.thumb.jpg)](img/change_hmo-additional-licence/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Licensing type; Which licence does this property have?: House in Multiple Occupation (HMO) additional licence, Continue (when changing an answer)


### You must get a valid gas safety certificate for this property

`gas-safety-certificate-missing` · GasCertMissingStepConfig

[![v1](img/change_gas-safety-certificate-missing/v1.thumb.jpg)](img/change_gas-safety-certificate-missing/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances?; Do you have a gas safety certificate for this property?: No, Continue (when changing an answer)


### Are you sure you want to remove validFile.png?

`remove-gas-safety-certificate-upload` · RemoveGasCertUploadStepConfig

[![v1](img/change_remove-gas-safety-certificate-upload/v1.thumb.jpg)](img/change_remove-gas-safety-certificate-upload/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Does the property have a gas supply or any gas appliances?; You’ve uploaded 1 file: Remove validFile.png (when changing an answer)


### What’s the expiry date on the Electrical Installation Condition Report?

`eicr-expiry-date` · EicrExpiryDateStepConfig

[![v1](img/change_eicr-expiry-date/v1.thumb.jpg)](img/change_eicr-expiry-date/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue (when changing an answer)


### You must get a valid electrical safety certificate for this property

`electrical-safety-certificate-missing` · ElectricalCertMissingStepConfig

[![v1](img/change_electrical-safety-certificate-missing/v1.thumb.jpg)](img/change_electrical-safety-certificate-missing/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: None of the above, Continue (when changing an answer)


### Upload the Electrical Installation Condition Report (EICR)

`eicr-file-upload` · UploadEicrStepConfig

[![v1](img/change_eicr-file-upload/v1.thumb.jpg)](img/change_eicr-file-upload/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### Are you sure you want to remove validFile.png?

`remove-eic-upload` · RemoveEicUploadStepConfig

[![v1](img/change_remove-eic-upload/v1.thumb.jpg)](img/change_remove-eic-upload/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; You’ve uploaded 1 file: Remove validFile.png (when changing an answer)


### You’ve uploaded 1 file

`check-eicr-uploads` · CheckEicrUploadsStepConfig

[![v1](img/change_check-eicr-uploads/v1.thumb.jpg)](img/change_check-eicr-uploads/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### You’ve uploaded 2 files

`check-eic-uploads` · CheckEicUploadsStepConfig

[![v1](img/change_check-eic-uploads/v1.thumb.jpg)](img/change_check-eic-uploads/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### Are you sure you want to remove validFile.png?

`remove-eicr-upload` · RemoveEicrUploadStepConfig

[![v1](img/change_remove-eicr-upload/v1.thumb.jpg)](img/change_remove-eicr-upload/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Which electrical safety certificate do you have for this property?; You’ve uploaded 1 file: Remove validFile.png (when changing an answer)


### Is an EPC required to let this property?

`is-epc-required` · IsEpcRequiredStepConfig

[![v1](img/change_is-epc-required/v1.thumb.jpg)](img/change_is-epc-required/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change; Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue (when changing an answer)


### Your property is missing an EPC

`epc-missing` · EpcMissingStepConfig

[![v1](img/change_epc-missing/v1.thumb.jpg)](img/change_epc-missing/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change; Is an EPC required to let this property?: Yes (when changing an answer)


### Why does this property not need an EPC to be let?

`epc-exemption` · EpcExemptionStepConfig

[![v1](img/change_epc-exemption/v1.thumb.jpg)](img/change_epc-exemption/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change; Is an EPC required to let this property?: No (when changing an answer)


### Rent charged every 4 weeks

`rent-amount` · RentAmountStepConfig

[![v1](img/change_rent-amount/v1.thumb.jpg)](img/change_rent-amount/v1.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change When rent is paid; How often do you charge rent?: Every 4 weeks (when changing an answer)

[![v2](img/change_rent-amount/v2.thumb.jpg)](img/change_rent-amount/v2.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change When rent is paid; How often do you charge rent?: Weekly (when changing an answer)

[![v3](img/change_rent-amount/v3.thumb.jpg)](img/change_rent-amount/v3.jpg)

Shown when Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change When rent is paid; How often do you charge rent?: Other (when changing an answer)


### What is your HMO mandatory licence number?

`hmo-mandatory-licence` · HmoMandatoryLicenceStepConfig

[![v1](img/hmo-mandatory-licence/v1.thumb.jpg)](img/hmo-mandatory-licence/v1.jpg)

Shown when Which licence does this property have?: House in Multiple Occupation (HMO) mandatory licence, Continue

[![v2](img/hmo-mandatory-licence/v2.thumb.jpg)](img/hmo-mandatory-licence/v2.jpg)

Shown when Which licence does this property have?: House in Multiple Occupation (HMO) mandatory licence, Continue; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Licensing number (when changing an answer)


### What is your HMO additional licence number?

`hmo-additional-licence` · HmoAdditionalLicenceStepConfig

[![v1](img/hmo-additional-licence/v1.thumb.jpg)](img/hmo-additional-licence/v1.jpg)

Shown when Which licence does this property have?: House in Multiple Occupation (HMO) additional licence, Continue

[![v2](img/hmo-additional-licence/v2.thumb.jpg)](img/hmo-additional-licence/v2.jpg)

Shown when Which licence does this property have?: House in Multiple Occupation (HMO) additional licence, Continue; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Licensing number (when changing an answer)


### You must get a valid gas safety certificate for this property

`gas-safety-certificate-missing` · GasCertMissingStepConfig

[![v1](img/gas-safety-certificate-missing/v1.thumb.jpg)](img/gas-safety-certificate-missing/v1.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Continue


### Confirm missing compliance certificates

`confirm-missing-compliance` · ReactivationConfirmMissingComplianceStepConfig

[![v1](img/confirm-missing-compliance/v1.thumb.jpg)](img/confirm-missing-compliance/v1.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Continue

[![v2](img/confirm-missing-compliance/v2.thumb.jpg)](img/confirm-missing-compliance/v2.jpg)

Shown when Which electrical safety certificate do you have for this property?: None of the above, Continue

[![v3](img/confirm-missing-compliance/v3.thumb.jpg)](img/confirm-missing-compliance/v3.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue


### This gas safety certificate has expired

`gas-safety-certificate-expired` · GasCertExpiredStepConfig

[![v1](img/gas-safety-certificate-expired/v1.thumb.jpg)](img/gas-safety-certificate-expired/v1.jpg)

Shown when When was this certificate issued?: Date: 7 December 2027


### Are you sure you want to remove validFile.png?

`remove-gas-safety-certificate-upload` · RemoveGasCertUploadStepConfig

[![v1](img/remove-gas-safety-certificate-upload/v1.thumb.jpg)](img/remove-gas-safety-certificate-upload/v1.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png


### What’s the expiry date on the Electrical Installation Condition Report?

`eicr-expiry-date` · EicrExpiryDateStepConfig

[![v1](img/eicr-expiry-date/v1.thumb.jpg)](img/eicr-expiry-date/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue

[![v2](img/eicr-expiry-date/v2.thumb.jpg)](img/eicr-expiry-date/v2.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Expiry date (when changing an answer)


### Upload the Electrical Installation Condition Report (EICR)

`eicr-file-upload` · UploadEicrStepConfig

[![v1](img/eicr-file-upload/v1.thumb.jpg)](img/eicr-file-upload/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue


### You’ve uploaded 1 file

`check-eicr-uploads` · CheckEicrUploadsStepConfig

[![v1](img/check-eicr-uploads/v1.thumb.jpg)](img/check-eicr-uploads/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue

[![v2](img/check-eicr-uploads/v2.thumb.jpg)](img/check-eicr-uploads/v2.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Your certificate (when changing an answer)

[![v3](img/check-eicr-uploads/v3.thumb.jpg)](img/check-eicr-uploads/v3.jpg)

Shown when Electrical safety certificate: Change Which electrical safety certificate do you have for this property?

[![v4](img/check-eicr-uploads/v4.thumb.jpg)](img/check-eicr-uploads/v4.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue; You’ve uploaded 1 file: Upload another file

[![v5](img/check-eicr-uploads/v5.thumb.jpg)](img/check-eicr-uploads/v5.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue; You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Upload another file

[![v6](img/check-eicr-uploads/v6.thumb.jpg)](img/check-eicr-uploads/v6.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue; You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Remove validFile.png


### You must get a valid electrical safety certificate for this property

`electrical-safety-certificate-missing` · ElectricalCertMissingStepConfig

[![v1](img/electrical-safety-certificate-missing/v1.thumb.jpg)](img/electrical-safety-certificate-missing/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: None of the above, Continue


### You need a different electrical safety certificate

`eic-expired` · EicExpiredStepConfig

[![v1](img/eic-expired/v1.thumb.jpg)](img/eic-expired/v1.jpg)

Shown when What’s the issue date on the Electrical Installation Certificate (EIC)?: Date: 7 December 2015


### Are you sure you want to remove validFile.png?

`remove-eic-upload` · RemoveEicUploadStepConfig

[![v1](img/remove-eic-upload/v1.thumb.jpg)](img/remove-eic-upload/v1.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png


### Are you sure you want to remove validFile.png?

`remove-eicr-upload` · RemoveEicrUploadStepConfig

[![v1](img/remove-eicr-upload/v1.thumb.jpg)](img/remove-eicr-upload/v1.jpg)

Shown when Electrical safety certificate: Change Which electrical safety certificate do you have for this property?


### Check this EPC

`check-epc-details` · ConfirmEpcRetrievedByUprnStepConfig

[![v1](img/check-epc-details/v1.thumb.jpg)](img/check-epc-details/v1.jpg)

Shown when EPC register search by address: EPC found


### Confirm when the current tenancy began

`epc-in-date-at-start-of-tenancy-check` · EpcInDateAtStartOfTenancyCheckStepConfig

[![v1](img/epc-in-date-at-start-of-tenancy-check/v1.thumb.jpg)](img/epc-in-date-at-start-of-tenancy-check/v1.jpg)

Shown when EPC register search by address: Expired EPC found

[![v2](img/epc-in-date-at-start-of-tenancy-check/v2.thumb.jpg)](img/epc-in-date-at-start-of-tenancy-check/v2.jpg)

Shown when EPC register search by address: Expired EPC found; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Was the EPC still in date when the current tenancy began? (when changing an answer)


### This property’s EPC has expired

`epc-expired` · EpcExpiredStepConfig

[![v1](img/change_epc-expired/v1.thumb.jpg)](img/change_epc-expired/v1.jpg)

Shown when EPC register search by address: Expired EPC found; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Was the EPC still in date when the current tenancy began?; Confirm when the current tenancy began: No (when changing an answer)


### You need a registered energy efficiency exemption to let this property

`has-mees-exemption` · HasMeesExemptionStepConfig

[![v1](img/has-mees-exemption/v1.thumb.jpg)](img/has-mees-exemption/v1.jpg)

Shown when EPC register search by address: Low rated EPC found

[![v2](img/has-mees-exemption/v2.thumb.jpg)](img/has-mees-exemption/v2.jpg)

Shown when EPC register search by address: Low rated EPC found; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Do you have a registered energy efficiency exemption for this property? (when changing an answer)


### Which energy efficiency exemption did you register for this property?

`mees-exemption` · MeesExemptionStepConfig

[![v1](img/mees-exemption/v1.thumb.jpg)](img/mees-exemption/v1.jpg)

Shown when EPC register search by address: Low rated EPC found

[![v2](img/mees-exemption/v2.thumb.jpg)](img/mees-exemption/v2.jpg)

Shown when EPC register search by address: Low rated EPC found; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Do you have a registered energy efficiency exemption for this property?; You need a registered energy efficiency exemption to let this property: Yes (when changing an answer)


### This property does not meet energy efficiency requirements for letting

`low-energy-rating` · LowEnergyRatingStepConfig

[![v1](img/change_low-energy-rating/v1.thumb.jpg)](img/change_low-energy-rating/v1.jpg)

Shown when EPC register search by address: Low rated EPC found; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Do you have a registered energy efficiency exemption for this property?; You need a registered energy efficiency exemption to let this property: No (when changing an answer)


### Is an EPC required to let this property?

`is-epc-required` · IsEpcRequiredStepConfig

[![v1](img/is-epc-required/v1.thumb.jpg)](img/is-epc-required/v1.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue

[![v2](img/is-epc-required/v2.thumb.jpg)](img/is-epc-required/v2.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Is an EPC required to let this property? (when changing an answer)


### Your property is missing an EPC

`epc-missing` · EpcMissingStepConfig

[![v1](img/epc-missing/v1.thumb.jpg)](img/epc-missing/v1.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue


### We could not find your EPC

`epc-not-found` · EpcNotFoundStepConfig

[![v1](img/epc-not-found/v1.thumb.jpg)](img/epc-not-found/v1.jpg)

Shown when EPC register search by certificate number: Certificate not found


### There’s a newer EPC for this property

`epc-superseded` · EpcSuperseededStepConfig

[![v1](img/epc-superseded/v1.thumb.jpg)](img/epc-superseded/v1.jpg)

Shown when EPC register search by certificate number: Superseded certificate found


### This property’s EPC has expired

`epc-expired` · EpcExpiredStepConfig

[![v1](img/epc-expired/v1.thumb.jpg)](img/epc-expired/v1.jpg)

Shown when EPC register search by address: Expired EPC found


### This electrical safety certificate has expired

`eicr-expired` · EicrExpiredStepConfig

[![v1](img/eicr-expired/v1.thumb.jpg)](img/eicr-expired/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Continue; What’s the expiry date on the Electrical Installation Condition Report?: Date: 7 November 2026


### This property does not meet energy efficiency requirements for letting

`low-energy-rating` · LowEnergyRatingStepConfig

[![v1](img/low-energy-rating/v1.thumb.jpg)](img/low-energy-rating/v1.jpg)

Shown when EPC register search by address: Low rated EPC found; You need a registered energy efficiency exemption to let this property: No


### Why does this property not need an EPC to be let?

`epc-exemption` · EpcExemptionStepConfig

[![v1](img/epc-exemption/v1.thumb.jpg)](img/epc-exemption/v1.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue; Is an EPC required to let this property?: No

[![v2](img/epc-exemption/v2.thumb.jpg)](img/epc-exemption/v2.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Continue; Is an EPC required to let this property?: No; Check your answers for: Inactive House, PRSDB Road, IN1 1AA: Change Why does this property not need an EPC? (when changing an answer)


### Property fee

`payment-summary` · PaymentSummaryStepConfig

[![v1](img/payment-summary/v1.thumb.jpg)](img/payment-summary/v1.jpg)

Shown when Starting point: Payment is due


### Your payment has been declined

`payment-failed` · PaymentFailedStepConfig

[![v1](img/payment-failed/v1.thumb.jpg)](img/payment-failed/v1.jpg)

Shown when Starting point: Payment is due; GOV.UK Pay payment status: Payment failed

[![v2](img/payment-failed/v2.thumb.jpg)](img/payment-failed/v2.jpg)

Shown when Starting point: Payment is due; GOV.UK Pay payment status: Payment cancelled


### Your payment is processing

`payment-return` · PaymentReturnStepConfig

[![v1](img/payment-return/v1.thumb.jpg)](img/payment-return/v1.jpg)

Shown when Starting point: Payment is due; GOV.UK Pay payment status: Payment still processing


### There is an active registration for this property

`already-registered` · ReactivationAlreadyRegisteredStepConfig

[![v1](img/already-registered/v1.thumb.jpg)](img/already-registered/v1.jpg)

Shown when Starting point: Address has been registered again


### Provide licensing later

`provide-licensing-later` · ProvideLicensingLaterStepConfig

_Not reached by the generator._

### Provide gas cert later

`provide-gas-safety-certificate-later` · ProvideGasCertLaterStepConfig

_Not reached by the generator._

### Provide electrical cert later

`provide-electrical-safety-certificate-later` · ProvideElectricalCertLaterStepConfig

_Not reached by the generator._

### Provide epc later

`provide-epc-later` · ProvideEpcLaterStepConfig

_Not reached by the generator._

### Provide tenancy details later

`provide-tenancy-details-later` · ProvideTenancyDetailsLaterStepConfig

_Not reached by the generator._
