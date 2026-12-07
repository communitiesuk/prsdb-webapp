# Register a property journey map

Generated 2026-12-07T16:47:28.292013700Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    subgraph c0["Property details"]
        subgraph c1["Property details"]
            subgraph c2["Property registration address"]
                n1["What is the property address? (2 variants)"]
                n2["Select your address (2 variants)"]
                n3["There’s already a registration for this address (2 variants)"]
                n83["No matching address in England found for ZZ9 9ZZ and Slate House"]
                n84["What is the property address?"]
                n85["What local council area is this property in? (2 variants)"]
            end
            n4["What type of property are you registering? (2 variants)"]
            n5["Number of bedrooms (2 variants)"]
        end
    end
    subgraph c3["People responsible for this property"]
        subgraph c4["Ownership and landlords"]
            subgraph c5["Joint landlords property registration"]
                subgraph c6["Invite joint landlords"]
                    n7["Invite a joint landlord to this property (2 variants)"]
                    n8["You’ve added 1 joint landlord (3 variants)"]
                    n86["Invite a joint landlord to this property"]
                    n87["Are you sure you want to remove jane.smith@example.com? (2 variants)"]
                    n150{"Has any joint landlords invited"}
                end
                n6["Invite joint landlords (2 variants)"]
                n149{"Has any joint landlords invited"}
            end
            subgraph c7["Ownership structure"]
                subgraph c8["Ownership type"]
                    n9["Do you own this property? (2 variants)"]
                    n10["What kind of ownership do you have? (2 variants)"]
                    n11["Which type of freehold do you have? (2 variants)"]
                end
                subgraph c9["Freeholders"]
                    subgraph c10["Freeholders details"]
                        subgraph c11["Freeholder address"]
                            subgraph c12["Address"]
                                n131["What is Jane Smith’s contact address?"]
                                n132["Select Jane Smith’s contact address"]
                                n135["What is Jane Smith’s contact address?"]
                                n136["Select Jane Smith’s contact address"]
                                n143["No matching address in the UK found for ZZ9 9ZZ and Slate House"]
                                n144["What is Jane Smith’s contact address?"]
                                n146["No matching address in the UK found for ZZ9 9ZZ and Slate House"]
                                n147["What is Jane Smith’s contact address?"]
                            end
                            n130["Does Jane Smith have a contact address in the UK?"]
                            n142["What is Jane Smith’s contact address?"]
                        end
                        n89["Can you provide this freeholder’s details?"]
                        n90["What is this freeholder’s name?"]
                        n91["Which contact information can you provide for Jane Smith?"]
                        n92["What is Jane Smith’s email address?"]
                        n93["You’ve added 1 freeholder (5 variants)"]
                        n133["Are you sure you want to remove Jane Smith? (2 variants)"]
                        n159{"Has any freeholders"}
                        n164{"Has any freeholders"}
                    end
                    n88["Add freeholders (2 variants)"]
                    n160{"Freeholders back routing"}
                    n165{"Freeholders back routing"}
                end
                subgraph c13["Superior landlords"]
                    subgraph c14["Superior landlords details"]
                        subgraph c15["Superior landlord address"]
                            n134["Does Jane Smith have a contact address in the UK?"]
                            n145["What is Jane Smith’s contact address?"]
                        end
                        n95["Can you provide the details of this person in the ownership chain?"]
                        n96["What is this person’s name?"]
                        n97["Which contact information can you provide for Jane Smith?"]
                        n98["What is Jane Smith’s email address?"]
                        n99["You’ve added 1 person in the ownership chain (4 variants)"]
                        n137["Are you sure you want to remove Jane Smith? (2 variants)"]
                        n166{"Has any superior landlords"}
                    end
                    n94["Other people in the ownership chain"]
                    n167{"Superior landlords back routing"}
                end
                n151{"Ownership structure routing"}
                n158{"Ownership structure routing"}
            end
            subgraph c16["Property manager"]
                n12["Property manager (2 variants)"]
                n13["Provide your property manager’s details (2 variants)"]
                n14["You’ve added a property manager (2 variants)"]
                n100["Are you sure you want to remove Jane Smith? (2 variants)"]
            end
        end
    end
    subgraph c17["Who the council should contact"]
        subgraph c18["Correspondence"]
            subgraph c19["Correspondence address"]
                n16["Where the council should send post about this property (2 variants)"]
                n17["Select a postal address (2 variants)"]
                n101["No matching address in England or Wales found for ZZ9 9ZZ and Slate House"]
                n102["Enter a postal address"]
            end
            n15["Where should the council send emails? (2 variants)"]
        end
    end
    subgraph c20["Tell us if this property is occupied"]
        n18["Is this property occupied by tenants? (2 variants)"]
    end
    subgraph c21["Who provides details"]
        n19["Who will provide details about how this property is rented out"]
        n103["Allow your letting agent or property manager to provide details"]
    end
    subgraph c22["Tell us if this property needs a licence"]
        subgraph c23["Licensing"]
            n20["Which licence does this property have? (2 variants)"]
            n21["What is your selective licence number? (2 variants)"]
            n104["Provide details about property licensing later"]
            n105["What is your HMO mandatory licence number?"]
            n106["What is your HMO additional licence number?"]
        end
    end
    subgraph c24["Gas safety certificate"]
        subgraph c25["Gas safety"]
            subgraph c26["Gas safety details"]
                n22["Does the property have a gas supply or any gas appliances? (2 variants)"]
                n23["Do you have a gas safety certificate for this property? (2 variants)"]
                n24["When was this certificate issued? (2 variants)"]
                n25["Upload the gas safety certificate (2 variants)"]
                n26["You’ve uploaded 1 file (6 variants)"]
                n107["Provide these details later"]
                n108["You must get a valid gas safety certificate for this property"]
                n109["This gas safety certificate has expired"]
                n110["Are you sure you want to remove validFile.png?"]
                n152{"Has any in collection"}
            end
            n27["Gas safety certificate (4 variants)"]
        end
    end
    subgraph c27["Electrical safety certificate"]
        subgraph c28["Electrical safety"]
            subgraph c29["Electrical safety details"]
                n28["Which electrical safety certificate do you have for this property? (2 variants)"]
                n29["What’s the issue date on the Electrical Installation Certificate (EIC)? (2 variants)"]
                n30["Upload the Electrical Installation Certificate (EIC) (2 variants)"]
                n31["You’ve uploaded 1 file (7 variants)"]
                n111["Provide your electrical safety certificate later"]
                n112["What’s the expiry date on the Electrical Installation Condition Report?"]
                n113["Upload the Electrical Installation Condition Report (EICR)"]
                n114["You’ve uploaded 1 file (5 variants)"]
                n115["You must get a valid electrical safety certificate for this property"]
                n116["You need a different electrical safety certificate"]
                n117["Are you sure you want to remove validFile.png?"]
                n138["This electrical safety certificate has expired"]
                n139["Are you sure you want to remove validFile.png?"]
                n153{"Has any in collection"}
                n162{"Has any in collection"}
                n168{"Has any in collection"}
            end
            n32["Electrical safety certificate (4 variants)"]
        end
    end
    subgraph c30["Energy performance certificate (EPC)"]
        subgraph c31["Epc"]
            subgraph c32["Epc details"]
                n33["Do you have an EPC for this property? (2 variants)"]
                n34["What is your EPC’s certificate number? (2 variants)"]
                n35["Confirm your EPC (2 variants)"]
                n118["Check this EPC"]
                n119["Confirm when the current tenancy began"]
                n120["You need a registered energy efficiency exemption to let this property"]
                n121["Which energy efficiency exemption did you register for this property?"]
                n122["Provide your EPC details later"]
                n123["Is an EPC required to let this property?"]
                n124["Your property is missing an EPC (2 variants)"]
                n125["We could not find your EPC"]
                n126["There’s a newer EPC for this property"]
                n127["This property’s EPC has expired (2 variants)"]
                n140["This property does not meet energy efficiency requirements for letting"]
                n141["Why does this property not need an EPC to be let?"]
                n154{"Epc lookup by uprn"}
                n155{"Epc age check"}
                n156{"Epc energy rating check"}
                n169{"Property occupied check"}
            end
            n36["Energy performance certificate (EPC) (8 variants)"]
        end
    end
    subgraph c33["Tenancy details"]
        subgraph c34["Tenancy details"]
            subgraph c35["Households and tenants"]
                n37["Number of households (2 variants)"]
                n38["How many people live here in total? (2 variants)"]
                n128["Provide tenancy details later"]
            end
            subgraph c36["Rent includes bills"]
                n39["Does the rent include any bills? (2 variants)"]
                n40["Which bills are included? (2 variants)"]
            end
            subgraph c37["Rent frequency and amount"]
                n42["How often do you charge rent? (2 variants)"]
                n43["Rent charged each month (5 variants)"]
            end
            n41["How is the property furnished? (2 variants)"]
        end
    end
    subgraph c38["Submit and pay"]
        subgraph c39["Payment"]
            n80["Property fee"]
            n82["Your payment has been declined (2 variants)"]
            n129["Your payment is processing"]
            n163{"Payment status check"}
        end
        n44["Check your answers for: Slate House, PRSDB Square, AA3 1AB (12 variants)"]
        n148["Confirm missing compliance certificates"]
        n157{"Has missing compliance"}
    end
    subgraph c40["Changing answers"]
        n45["What is the property address?"]
        n46["What local council area is this property in?"]
        n47["Invite a joint landlord to this property"]
        n48["Are you sure you want to remove jane.smith@example.com? (2 variants)"]
        n49["You’ve added 2 joint landlords"]
        n50["Add freeholders (2 variants)"]
        n51["Can you provide this freeholder’s details?"]
        n52["What is this freeholder’s name?"]
        n53["You’ve added 1 freeholder"]
        n54["Which contact information can you provide for Jane Smith?"]
        n55["Other people in the ownership chain"]
        n56["Are you sure you want to remove this unknown freeholder?"]
        n57["Enter a postal address"]
        n58["Are you sure you want to change this?"]
        n59["Allow your letting agent or property manager to provide details"]
        n60["Provide details about property licensing later"]
        n61["What is your HMO mandatory licence number?"]
        n62["What is your HMO additional licence number?"]
        n63["Provide these details later"]
        n64["You must get a valid gas safety certificate for this property"]
        n65["Are you sure you want to remove validFile.png?"]
        n66["Provide your electrical safety certificate later"]
        n67["What’s the expiry date on the Electrical Installation Condition Report?"]
        n68["You must get a valid electrical safety certificate for this property"]
        n69["Upload the Electrical Installation Condition Report (EICR)"]
        n70["Are you sure you want to remove validFile.png?"]
        n71["You’ve uploaded 1 file"]
        n72["You’ve uploaded 2 files"]
        n73["Are you sure you want to remove validFile.png?"]
        n74["Provide your EPC details later"]
        n75["Is an EPC required to let this property?"]
        n76["Your property is missing an EPC"]
        n77["Why does this property not need an EPC to be let?"]
        n78["Provide tenancy details later"]
        n79["Rent charged every 4 weeks (3 variants)"]
    end
    n0["Register a rental property"]
    n81(["Property registered (7 variants)"])
    n161{"Who provides update routing"}
    journeyStart --> n0
    n0 -->|"Property details"| n1
    n1 -->|"Find address"| n2
    n1 -->|"Postcode: ZZ9 9ZZ"| n83
    n2 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB / Grate House, PRSDB Road, AA3 1AB"| n4
    n2 -->|"Registered House, PRSDB Road, AA3 1AB / Stage House, PRSDB Road, AA3 1AB"| n3
    n2 -->|"I want to manually enter my address"| n84
    n2 -->|"Search again"| n1
    n4 --> n5
    n5 --> n149
    n149 -->|"No landlords"| n6
    n6 -->|"Yes"| n150
    n150 -->|"No landlords"| n7
    n6 -->|"No, I am the only landlord for this property"| n9
    n7 --> n8
    n8 -->|"Save and continue"| n9
    n8 -->|"Add another landlord / Change Joint landlord 1 / Change Joint landlord 2"| n86
    n8 -->|"Remove Joint landlord 1 / Remove Joint landlord 2"| n87
    n9 -->|"Yes"| n10
    n9 -->|"No"| n151
    n151 -->|"Ask freeholders and superior landlords / Ask freeholders"| n88
    n10 -->|"Freehold / Freehold, Leasehold"| n11
    n10 -->|"Leasehold"| n151
    n11 --> n151
    n151 -->|"Skip all"| n12
    n12 -->|"Yes"| n13
    n12 -->|"No, I manage this property (or another joint landlord does)"| n15
    n13 --> n14
    n14 -->|"Save and continue"| n15
    n14 -->|"Change"| n13
    n14 -->|"Remove"| n100
    n15 --> n16
    n16 -->|"Find address"| n17
    n16 -->|"Postcode: ZZ9 9ZZ"| n101
    n17 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n18
    n17 -->|"I want to manually enter my address"| n102
    n17 -->|"Search again"| n16
    n18 -->|"Yes"| n19
    n18 -->|"No"| n20
    n19 -->|"I will provide these details"| n20
    n19 -->|"My letting agent or property manager"| n103
    n20 -->|"Selective licence, Save and continue"| n21
    n20 -->|"Selective licence, Provide this later / House in Multiple Occupation (HMO) mandatory licence, Provide this later and 2 more"| n104
    n20 -->|"House in Multiple Occupation (HMO) mandatory licence, Save and continue"| n105
    n20 -->|"House in Multiple Occupation (HMO) additional licence, Save and continue"| n106
    n20 -->|"This property does not need a licence, Save and continue"| n22
    n21 --> n22
    n22 -->|"Yes, Save and continue"| n23
    n22 -->|"Yes, Provide this later / No, Provide this later"| n107
    n22 -->|"No, Save and continue"| n27
    n23 -->|"Yes, Save and continue"| n24
    n23 -->|"No, Save and continue"| n108
    n24 -->|"Save and continue"| n152
    n152 -->|"No members"| n25
    n24 -->|"Date: 7 December 2027"| n109
    n25 --> n26
    n26 -->|"Save and continue"| n27
    n26 -->|"Upload another file"| n25
    n26 -->|"Remove validFile.png"| n110
    n27 -->|"Save and continue"| n0
    n27 -->|"Change Does the property have a gas supply or any gas appliances?"| n22
    n27 -->|"Change Do you have a valid gas safety certificate for this property? / Change Do you have a gas safety certificate for this property?"| n23
    n27 -->|"Change Issue date"| n24
    n27 -->|"Change Your certificate"| n26
    n0 -->|"People responsible for this property"| n8
    n0 -->|"Who the council should contact"| n15
    n0 -->|"Tell us if this property is occupied"| n18
    n0 -->|"Who will provide these details"| n19
    n0 -->|"Tell us if this property needs a licence"| n20
    n0 -->|"Gas safety certificate"| n22
    n0 -->|"Electrical safety certificate"| n28
    n28 -->|"Electrical Installation Certificate (EIC), Save and continue"| n29
    n28 -->|"Electrical Installation Certificate (EIC), Provide this later / Electrical Installation Condition Report (EICR), Provide this later / None of the above, Provide this later"| n111
    n28 -->|"Electrical Installation Condition Report (EICR), Save and continue"| n112
    n28 -->|"None of the above, Save and continue"| n115
    n29 -->|"Save and continue"| n153
    n153 -->|"No members"| n30
    n29 -->|"Date: 7 December 2015"| n116
    n30 --> n31
    n31 -->|"Save and continue"| n32
    n31 -->|"Upload another file"| n30
    n31 -->|"Remove validFile.png"| n117
    n32 -->|"Save and continue"| n0
    n32 -->|"Change Which electrical safety certificate do you have for this property?"| n28
    n32 -->|"Change Issue date"| n29
    n32 -->|"Change Your certificate"| n31
    n0 -->|"Energy performance certificate (EPC)"| n154
    n154 -->|"Not found"| n33
    n154 -->|"Epc found"| n118
    n33 -->|"Yes, Save and continue"| n34
    n33 -->|"Yes, Provide details later / No (for example, the property does not require an EPC to be let), Provide details later"| n122
    n33 -->|"No (for example, the property does not require an EPC to be let), Save and continue"| n123
    n34 -->|"Search"| n35
    n34 -->|"Search"| n125
    n34 -->|"Search"| n126
    n35 -->|"Yes"| n155
    n155 -->|"Epc 10 years or newer"| n156
    n156 -->|"Epc meets energy requirements"| n36
    n35 -->|"No, search again"| n34
    n36 -->|"Save and continue"| n0
    n36 -->|"Change / Change Do you have an EPC for this property?"| n154
    n0 -->|"Tenancy details"| n37
    n37 -->|"Save and continue"| n38
    n37 -->|"Provide this later"| n128
    n38 --> n39
    n39 -->|"Yes"| n40
    n39 -->|"No"| n41
    n40 --> n41
    n41 --> n42
    n42 --> n43
    n43 --> n44
    n44 --> n157
    n157 -->|"Unoccupied or valid certificates or delegated"| n80
    n2 -.->|"I want to manually enter my address"| n45
    n45 -.->|"Continue"| n46
    n46 -.->|"ADUR DISTRICT COUNCIL"| n44
    n8 -.->|"Add another landlord / Change Joint landlord 1"| n47
    n8 -.->|"Remove Joint landlord 1"| n48
    n47 -.->|"Save and continue"| n49
    n48 -.->|"Yes"| n6
    n48 -.->|"No / Cancel"| n8
    n49 -.->|"Change Joint landlord 2"| n47
    n49 -.->|"Remove Joint landlord 2"| n48
    n158 -.->|"Ask freeholders and superior landlords / Ask freeholders"| n50
    n50 -.->|"Add first freeholder"| n159
    n159 -.->|"No members"| n51
    n51 -.->|"Yes"| n52
    n51 -.->|"No"| n53
    n52 -.->|"Save and continue"| n54
    n53 -.->|"Save and continue"| n160
    n160 -.->|"Some members"| n55
    n53 -.->|"Add another freeholder / Change"| n51
    n53 -.->|"Remove"| n56
    n17 -.->|"I want to manually enter my address"| n57
    n57 -.->|"Confirm and continue"| n44
    n161 -.->|"Changed to letting agent"| n58
    n58 -.->|"Continue with the change"| n59
    n59 -.->|"Save and continue"| n44
    n20 -.->|"Selective licence, Provide this later / House in Multiple Occupation (HMO) mandatory licence, Provide this later and 2 more"| n60
    n20 -.->|"House in Multiple Occupation (HMO) mandatory licence, Save and continue"| n61
    n20 -.->|"House in Multiple Occupation (HMO) additional licence, Save and continue"| n62
    n60 -.->|"Save and continue"| n44
    n61 -.->|"Save and continue"| n44
    n62 -.->|"Save and continue"| n44
    n22 -.->|"Yes, Provide this later / No, Provide this later"| n63
    n23 -.->|"No, Save and continue"| n64
    n63 -.->|"Continue"| n44
    n64 -.->|"Continue without a valid gas safety certificate"| n44
    n26 -.->|"Remove validFile.png"| n65
    n28 -.->|"Electrical Installation Certificate (EIC), Provide this later / Electrical Installation Condition Report (EICR), Provide this later / None of the above, Provide this later"| n66
    n28 -.->|"Electrical Installation Condition Report (EICR), Save and continue"| n67
    n28 -.->|"None of the above, Save and continue"| n68
    n66 -.->|"Save and continue"| n44
    n67 -.->|"Save and continue"| n162
    n162 -.->|"No members"| n69
    n68 -.->|"Continue without a valid electrical safety certificate"| n44
    n31 -.->|"Remove validFile.png"| n70
    n69 -.->|"Upload a file"| n71
    n30 -.->|"Upload a file"| n72
    n70 -.->|"Yes"| n30
    n70 -.->|"No / Cancel"| n31
    n71 -.->|"Save and continue"| n44
    n71 -.->|"Upload another file"| n69
    n71 -.->|"Remove validFile.png"| n73
    n33 -.->|"Yes, Provide details later / No (for example, the property does not require an EPC to be let), Provide details later"| n74
    n33 -.->|"No (for example, the property does not require an EPC to be let), Save and continue"| n75
    n74 -.->|"Save and continue"| n44
    n75 -.->|"Yes"| n76
    n75 -.->|"No"| n77
    n76 -.->|"Continue anyway"| n44
    n77 -.->|"It has protected architectural or historical merit / It’s smaller than 50 metres squared and 3 more"| n44
    n37 -.->|"Provide this later"| n78
    n78 -.->|"Save and continue"| n44
    n42 -.->|"Every 4 weeks / Weekly / Other"| n79
    n80 -->|"Go to payment"| n81
    n80 -->|"Go to payment"| n129
    n80 -->|"Go to payment"| n163
    n163 -->|"Failure / Not completed"| n82
    n83 -->|"Enter address manually"| n84
    n83 -->|"search again"| n1
    n84 --> n85
    n85 --> n4
    n86 --> n8
    n87 -->|"Yes"| n6
    n87 -->|"No / Cancel / Yes"| n8
    n88 --> n164
    n164 -->|"No members"| n89
    n89 -->|"Yes"| n90
    n89 -->|"No"| n93
    n90 --> n91
    n91 -->|"Email address"| n92
    n91 -->|"Postal address"| n130
    n92 --> n93
    n93 -->|"Save and continue"| n165
    n165 -->|"Some members"| n94
    n93 -->|"Add another freeholder / Change"| n89
    n93 -->|"Remove"| n133
    n94 -->|"Yes, add first person in the ownership chain"| n166
    n166 -->|"No members"| n95
    n94 -->|"No"| n12
    n95 -->|"Yes"| n96
    n95 -->|"No"| n99
    n96 --> n97
    n97 -->|"Email address"| n98
    n97 -->|"Postal address"| n134
    n98 --> n99
    n99 -->|"Save and continue"| n167
    n167 -->|"Some members"| n12
    n99 -->|"Add another person in the ownership chain / Change"| n95
    n99 -->|"Remove"| n137
    n151 -->|"Ask superior landlords"| n94
    n164 -->|"Some members"| n93
    n165 -->|"Some members"| n12
    n100 -->|"Yes"| n12
    n100 -->|"No / Cancel"| n14
    n101 -->|"Enter address manually"| n102
    n101 -->|"search again"| n16
    n102 --> n18
    n103 --> n44
    n104 --> n22
    n105 --> n22
    n106 --> n22
    n107 --> n27
    n108 --> n27
    n109 -->|"Continue without a valid gas safety certificate"| n27
    n109 -->|"Change the issue date"| n24
    n110 -->|"Yes"| n25
    n110 -->|"No / Cancel / Yes"| n26
    n24 -->|"Save and continue"| n26
    n111 --> n32
    n112 -->|"Save and continue"| n168
    n168 -->|"No members"| n113
    n112 -->|"Date: 7 November 2026"| n138
    n113 --> n114
    n114 -->|"Save and continue"| n32
    n114 -->|"Upload another file"| n113
    n114 -->|"Remove validFile.png"| n139
    n32 -->|"Change Expiry date"| n112
    n32 -->|"Change Your certificate"| n114
    n115 --> n32
    n116 -->|"Continue without a valid electrical safety certificate"| n32
    n116 -->|"Change the issue date"| n29
    n117 -->|"Yes"| n30
    n117 -->|"No / Cancel / Yes"| n31
    n29 -->|"Save and continue"| n31
    n118 -->|"Yes"| n155
    n118 -->|"No (use a different EPC or the property does not need one)"| n33
    n155 -->|"Epc older than 10 years"| n169
    n169 -->|"Yes"| n119
    n119 -->|"Yes"| n156
    n119 -->|"No"| n127
    n36 -->|"Change Was the EPC still in date when the current tenancy began?"| n119
    n156 -->|"Epc low energy rating"| n120
    n120 -->|"Yes"| n121
    n120 -->|"No"| n140
    n121 --> n36
    n36 -->|"Change Do you have a registered energy efficiency exemption for this property?"| n120
    n36 -->|"Change Registered exemption"| n121
    n122 --> n36
    n123 -->|"Yes"| n124
    n123 -->|"No"| n141
    n124 --> n36
    n36 -->|"Change Is an EPC required to let this property?"| n123
    n125 -->|"I do not have an EPC for this property"| n123
    n125 -->|"search again"| n34
    n126 -->|"Continue with most recent EPC"| n155
    n126 -->|"Search by certificate number again"| n34
    n127 --> n36
    n128 --> n44
    n129 -->|"Check payment status"| n129
    n130 -->|"Yes"| n131
    n130 -->|"No"| n142
    n131 -->|"Find address"| n132
    n131 -->|"Postcode: ZZ9 9ZZ"| n143
    n132 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n93
    n132 -->|"I want to manually enter my address"| n144
    n132 -->|"Search again"| n131
    n133 -->|"Yes"| n88
    n133 -->|"No / Cancel / Yes"| n93
    n134 -->|"Yes"| n135
    n134 -->|"No"| n145
    n135 -->|"Find address"| n136
    n135 -->|"Postcode: ZZ9 9ZZ"| n146
    n136 -->|"Slate House, PRSDB Square, AA3 1AB / Slate House, PRSDB Road, AA3 1AB and 3 more"| n99
    n136 -->|"I want to manually enter my address"| n147
    n136 -->|"Search again"| n135
    n137 -->|"Yes"| n94
    n137 -->|"No / Cancel / Yes"| n99
    n138 -->|"Continue without a valid electrical safety certificate"| n32
    n138 -->|"Change the expiry date"| n112
    n139 -->|"Yes"| n113
    n139 -->|"No / Cancel / Yes"| n114
    n112 -->|"Save and continue"| n114
    n140 --> n36
    n141 --> n36
    n36 -->|"Change Why does this property not need an EPC?"| n141
    n142 --> n93
    n143 -->|"Enter address manually"| n144
    n143 -->|"search again"| n131
    n144 --> n93
    n145 --> n99
    n146 -->|"Enter address manually"| n147
    n146 -->|"search again"| n135
    n147 --> n99
    n0 -->|"People responsible for this property"| n6
    n0 -->|"Submit and pay"| n44
    n169 -->|"No"| n127
    n157 -->|"Occupied and has invalid certificates"| n148
    n148 -->|"Yes (at risk of prosecution or fine)"| n80
    n148 -->|"No, go back"| n44
    n133 -->|"No members"| n165
    n137 -->|"No members"| n167
    n129 -->|"Complete"| n163
    n149 -.->|"Some landlords (not walked)"| n150
    n150 -.->|"Some landlords (not walked)"| n8
    n166 -.->|"Some members (not walked)"| n99
    n152 -->|"Some members"| n26
    n153 -->|"Some members"| n31
    n168 -.->|"No members (not walked)"| n113
    n168 -.->|"Some members (not walked)"| n114
    n163 -->|"Success"| n81
    n163 -->|"In progress"| n129
    n163 -.->|"Quote expired (not walked)"| n80
    n165 -->|"No members"| n88
    n167 -->|"No members"| n94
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
    class n45 change
    class n46 change
    class n47 change
    class n48 change
    class n49 change
    class n50 change
    class n51 change
    class n52 change
    class n53 change
    class n54 change
    class n55 change
    class n56 change
    class n57 change
    class n58 change
    class n59 change
    class n60 change
    class n61 change
    class n62 change
    class n63 change
    class n64 change
    class n65 change
    class n66 change
    class n67 change
    class n68 change
    class n69 change
    class n70 change
    class n71 change
    class n72 change
    class n73 change
    class n74 change
    class n75 change
    class n76 change
    class n77 change
    class n78 change
    class n79 change
    class n81 terminal
    class n149 decision
    class n150 decision
    class n151 decision
    class n152 decision
    class n153 decision
    class n154 decision
    class n155 decision
    class n156 decision
    class n157 decision
    class n158 decision
    class n159 decision
    class n160 decision
    class n161 decision
    class n162 decision
    class n163 decision
    class n164 decision
    class n165 decision
    class n166 decision
    class n167 decision
    class n168 decision
    class n169 decision
```

## Pages

### Register a rental property

`task-list` · PropertyRegistrationTaskListStepConfig

[![v1](img/task-list/v1.thumb.jpg)](img/task-list/v1.jpg)

Shown on the default route


### What is the property address?

`lookup-address` · LookupAddressStepConfig

[![v1](img/lookup-address/v1.thumb.jpg)](img/lookup-address/v1.jpg)

Shown on the default route

[![v2](img/lookup-address/v2.thumb.jpg)](img/lookup-address/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Address (when changing an answer)


### Select your address

`select-address` · SelectAddressStepConfig

[![v1](img/select-address/v1.thumb.jpg)](img/select-address/v1.jpg)

Shown on the default route

[![v2](img/select-address/v2.thumb.jpg)](img/select-address/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Address (when changing an answer)


### There’s already a registration for this address

`already-registered` · AlreadyRegisteredStepConfig

[![v1](img/already-registered/v1.thumb.jpg)](img/already-registered/v1.jpg)

Shown when Select your address: Registered House, PRSDB Road, AA3 1AB

[![v2](img/already-registered/v2.thumb.jpg)](img/already-registered/v2.jpg)

Shown when Select your address: Stage House, PRSDB Road, AA3 1AB


### What type of property are you registering?

`property-type` · PropertyTypeStepConfig

[![v1](img/property-type/v1.thumb.jpg)](img/property-type/v1.jpg)

Shown on the default route

[![v2](img/property-type/v2.thumb.jpg)](img/property-type/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Property type (when changing an answer)


### Number of bedrooms

`number-of-bedrooms` · BedroomsStepConfig

[![v1](img/number-of-bedrooms/v1.thumb.jpg)](img/number-of-bedrooms/v1.jpg)

Shown on the default route

[![v2](img/number-of-bedrooms/v2.thumb.jpg)](img/number-of-bedrooms/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Number of bedrooms (when changing an answer)


### Invite joint landlords

`has-joint-landlords` · HasJointLandlordsConfig

[![v1](img/has-joint-landlords/v1.thumb.jpg)](img/has-joint-landlords/v1.jpg)

Shown on the default route

[![v2](img/has-joint-landlords/v2.thumb.jpg)](img/has-joint-landlords/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations; Are you sure you want to remove jane.smith@example.com?: Yes (when changing an answer)


### Invite a joint landlord to this property

`invite-joint-landlord` · InviteJointLandlordStepConfig

[![v1](img/invite-joint-landlord/v1.thumb.jpg)](img/invite-joint-landlord/v1.jpg)

Shown on the default route

[![v2](img/invite-joint-landlord/v2.thumb.jpg)](img/invite-joint-landlord/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations; Invite joint landlords: Yes (when changing an answer)


### You’ve added 1 joint landlord

`check-joint-landlords` · CheckJointLandlordsStepConfig

[![v1](img/check-joint-landlords/v1.thumb.jpg)](img/check-joint-landlords/v1.jpg)

Shown on the default route

[![v2](img/check-joint-landlords/v2.thumb.jpg)](img/check-joint-landlords/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations (when changing an answer)

[![v3](img/check-joint-landlords/v3.thumb.jpg)](img/check-joint-landlords/v3.jpg)

Shown when You’ve added 1 joint landlord: Add another landlord


### Do you own this property?

`owns-property` · OwnsPropertyStepConfig

[![v1](img/owns-property/v1.thumb.jpg)](img/owns-property/v1.jpg)

Shown on the default route

[![v2](img/owns-property/v2.thumb.jpg)](img/owns-property/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property? (when changing an answer)


### What kind of ownership do you have?

`ownership-kind` · OwnershipKindStepConfig

[![v1](img/ownership-kind/v1.thumb.jpg)](img/ownership-kind/v1.jpg)

Shown on the default route

[![v2](img/ownership-kind/v2.thumb.jpg)](img/ownership-kind/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; Do you own this property?: Yes (when changing an answer)


### Which type of freehold do you have?

`freehold-type` · FreeholdTypeStepConfig

[![v1](img/freehold-type/v1.thumb.jpg)](img/freehold-type/v1.jpg)

Shown on the default route

[![v2](img/freehold-type/v2.thumb.jpg)](img/freehold-type/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; What kind of ownership do you have?: Freehold (when changing an answer)


### Property manager

`property-manager` · PropertyManagerStepConfig

[![v1](img/property-manager/v1.thumb.jpg)](img/property-manager/v1.jpg)

Shown on the default route

[![v2](img/property-manager/v2.thumb.jpg)](img/property-manager/v2.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does); Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Are you using a property manager? (when changing an answer)


### Provide your property manager’s details

`property-manager-details` · PropertyManagerDetailsStepConfig

[![v1](img/property-manager-details/v1.thumb.jpg)](img/property-manager-details/v1.jpg)

Shown on the default route

[![v2](img/property-manager-details/v2.thumb.jpg)](img/property-manager-details/v2.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does); Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Are you using a property manager?; Property manager: Yes (when changing an answer)


### You’ve added a property manager

`check-property-manager` · CheckPropertyManagerStepConfig

[![v1](img/check-property-manager/v1.thumb.jpg)](img/check-property-manager/v1.jpg)

Shown on the default route

[![v2](img/check-property-manager/v2.thumb.jpg)](img/check-property-manager/v2.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does); Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Are you using a property manager? (when changing an answer)


### Where should the council send emails?

`correspondence-email` · CorrespondenceEmailStepConfig

[![v1](img/correspondence-email/v1.thumb.jpg)](img/correspondence-email/v1.jpg)

Shown on the default route

[![v2](img/correspondence-email/v2.thumb.jpg)](img/correspondence-email/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Email address (when changing an answer)


### Where the council should send post about this property

`correspondence-address/lookup-address` · LookupAddressStepConfig

[![v1](img/correspondence-address_lookup-address/v1.thumb.jpg)](img/correspondence-address_lookup-address/v1.jpg)

Shown on the default route

[![v2](img/correspondence-address_lookup-address/v2.thumb.jpg)](img/correspondence-address_lookup-address/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Postal address (when changing an answer)


### Select a postal address

`correspondence-address/select-address` · SelectAddressStepConfig

[![v1](img/correspondence-address_select-address/v1.thumb.jpg)](img/correspondence-address_select-address/v1.jpg)

Shown on the default route

[![v2](img/correspondence-address_select-address/v2.thumb.jpg)](img/correspondence-address_select-address/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Postal address (when changing an answer)


### Is this property occupied by tenants?

`occupancy` · OccupiedStepConfig

[![v1](img/occupancy/v1.thumb.jpg)](img/occupancy/v1.jpg)

Shown on the default route

[![v2](img/occupancy/v2.thumb.jpg)](img/occupancy/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Is this property occupied by tenants? (when changing an answer)


### Who will provide details about how this property is rented out

`who-provides-rental-details` · WhoProvidesRentalDetailsStepConfig

[![v1](img/who-provides-rental-details/v1.thumb.jpg)](img/who-provides-rental-details/v1.jpg)

Shown on the default route


### Which licence does this property have?

`licensing-type` · LicensingTypeStepConfig

[![v1](img/licensing-type/v1.thumb.jpg)](img/licensing-type/v1.jpg)

Shown on the default route

[![v2](img/licensing-type/v2.thumb.jpg)](img/licensing-type/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Licensing type (when changing an answer)


### What is your selective licence number?

`selective-licence` · SelectiveLicenceStepConfig

[![v1](img/selective-licence/v1.thumb.jpg)](img/selective-licence/v1.jpg)

Shown on the default route

[![v2](img/selective-licence/v2.thumb.jpg)](img/selective-licence/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Licensing type; Which licence does this property have?: Selective licence, Save and continue (when changing an answer)


### Does the property have a gas supply or any gas appliances?

`has-gas-supply` · HasGasSupplyStepConfig

[![v1](img/has-gas-supply/v1.thumb.jpg)](img/has-gas-supply/v1.jpg)

Shown on the default route

[![v2](img/has-gas-supply/v2.thumb.jpg)](img/has-gas-supply/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances? (when changing an answer)


### Do you have a gas safety certificate for this property?

`has-gas-safety` · HasGasCertStepConfig

[![v1](img/has-gas-safety/v1.thumb.jpg)](img/has-gas-safety/v1.jpg)

Shown on the default route

[![v2](img/has-gas-safety/v2.thumb.jpg)](img/has-gas-safety/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances?; Does the property have a gas supply or any gas appliances?: Yes, Save and continue (when changing an answer)


### When was this certificate issued?

`gas-safety-certificate-issue-date` · GasCertIssueDateStepConfig

[![v1](img/gas-safety-certificate-issue-date/v1.thumb.jpg)](img/gas-safety-certificate-issue-date/v1.jpg)

Shown on the default route

[![v2](img/gas-safety-certificate-issue-date/v2.thumb.jpg)](img/gas-safety-certificate-issue-date/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances?; Do you have a gas safety certificate for this property?: Yes, Save and continue (when changing an answer)


### Upload the gas safety certificate

`gas-safety-certificate-file-upload` · UploadGasCertStepConfig

[![v1](img/gas-safety-certificate-file-upload/v1.thumb.jpg)](img/gas-safety-certificate-file-upload/v1.jpg)

Shown on the default route

[![v2](img/gas-safety-certificate-file-upload/v2.thumb.jpg)](img/gas-safety-certificate-file-upload/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances?; You’ve uploaded 1 file: Upload another file (when changing an answer)


### You’ve uploaded 1 file

`check-gas-safety-certificate-uploads` · CheckGasCertUploadsStepConfig

[![v1](img/check-gas-safety-certificate-uploads/v1.thumb.jpg)](img/check-gas-safety-certificate-uploads/v1.jpg)

Shown on the default route

[![v2](img/check-gas-safety-certificate-uploads/v2.thumb.jpg)](img/check-gas-safety-certificate-uploads/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances? (when changing an answer)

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

Shown when Does the property have a gas supply or any gas appliances?: Yes, Provide this later

[![v3](img/check-gas-safety-answers/v3.thumb.jpg)](img/check-gas-safety-answers/v3.jpg)

Shown when Does the property have a gas supply or any gas appliances?: No, Save and continue

[![v4](img/check-gas-safety-answers/v4.thumb.jpg)](img/check-gas-safety-answers/v4.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Save and continue


### Which electrical safety certificate do you have for this property?

`has-electrical-safety` · HasElectricalCertStepConfig

[![v1](img/has-electrical-safety/v1.thumb.jpg)](img/has-electrical-safety/v1.jpg)

Shown on the default route

[![v2](img/has-electrical-safety/v2.thumb.jpg)](img/has-electrical-safety/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### What’s the issue date on the Electrical Installation Certificate (EIC)?

`eic-issue-date` · EicIssueDateStepConfig

[![v1](img/eic-issue-date/v1.thumb.jpg)](img/eic-issue-date/v1.jpg)

Shown on the default route

[![v2](img/eic-issue-date/v2.thumb.jpg)](img/eic-issue-date/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: Electrical Installation Certificate (EIC), Save and continue (when changing an answer)


### Upload the Electrical Installation Certificate (EIC)

`eic-file-upload` · UploadEicStepConfig

[![v1](img/eic-file-upload/v1.thumb.jpg)](img/eic-file-upload/v1.jpg)

Shown on the default route

[![v2](img/eic-file-upload/v2.thumb.jpg)](img/eic-file-upload/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; You’ve uploaded 1 file: Upload another file (when changing an answer)


### You’ve uploaded 1 file

`check-eic-uploads` · CheckEicUploadsStepConfig

[![v1](img/check-eic-uploads/v1.thumb.jpg)](img/check-eic-uploads/v1.jpg)

Shown on the default route

[![v2](img/check-eic-uploads/v2.thumb.jpg)](img/check-eic-uploads/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property? (when changing an answer)

[![v3](img/check-eic-uploads/v3.thumb.jpg)](img/check-eic-uploads/v3.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; Are you sure you want to remove validFile.png?: No (when changing an answer)

[![v4](img/check-eic-uploads/v4.thumb.jpg)](img/check-eic-uploads/v4.jpg)

Shown when You’ve uploaded 1 file: Upload another file

[![v5](img/check-eic-uploads/v5.thumb.jpg)](img/check-eic-uploads/v5.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png

[![v6](img/check-eic-uploads/v6.thumb.jpg)](img/check-eic-uploads/v6.jpg)

Shown when You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Upload another file

[![v7](img/check-eic-uploads/v7.thumb.jpg)](img/check-eic-uploads/v7.jpg)

Shown when You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Remove validFile.png


### Electrical safety certificate

`check-electrical-safety-answers` · CheckElectricalSafetyAnswersStepConfig

[![v1](img/check-electrical-safety-answers/v1.thumb.jpg)](img/check-electrical-safety-answers/v1.jpg)

Shown on the default route

[![v2](img/check-electrical-safety-answers/v2.thumb.jpg)](img/check-electrical-safety-answers/v2.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Certificate (EIC), Provide this later

[![v3](img/check-electrical-safety-answers/v3.thumb.jpg)](img/check-electrical-safety-answers/v3.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue

[![v4](img/check-electrical-safety-answers/v4.thumb.jpg)](img/check-electrical-safety-answers/v4.jpg)

Shown when Which electrical safety certificate do you have for this property?: None of the above, Save and continue


### Do you have an EPC for this property?

`has-epc` · HasEpcStepConfig

[![v1](img/has-epc/v1.thumb.jpg)](img/has-epc/v1.jpg)

Shown on the default route

[![v2](img/has-epc/v2.thumb.jpg)](img/has-epc/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change (when changing an answer)


### What is your EPC’s certificate number?

`find-your-epc` · FindYourEpcStepConfig

[![v1](img/find-your-epc/v1.thumb.jpg)](img/find-your-epc/v1.jpg)

Shown on the default route

[![v2](img/find-your-epc/v2.thumb.jpg)](img/find-your-epc/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change; Do you have an EPC for this property?: Yes, Save and continue (when changing an answer)


### Confirm your EPC

`confirm-epc-details` · ConfirmEpcDetailsRetrievedByCertificateNumberStepConfig

[![v1](img/confirm-epc-details/v1.thumb.jpg)](img/confirm-epc-details/v1.jpg)

Shown on the default route

[![v2](img/confirm-epc-details/v2.thumb.jpg)](img/confirm-epc-details/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change (when changing an answer)


### Energy performance certificate (EPC)

`check-epc-answers` · CheckEpcAnswersStepConfig

[![v1](img/check-epc-answers/v1.thumb.jpg)](img/check-epc-answers/v1.jpg)

Shown on the default route

[![v2](img/check-epc-answers/v2.thumb.jpg)](img/check-epc-answers/v2.jpg)

Shown when EPC register search by address: Expired EPC found

[![v3](img/check-epc-answers/v3.thumb.jpg)](img/check-epc-answers/v3.jpg)

Shown when EPC register search by address: Low rated EPC found

[![v4](img/check-epc-answers/v4.thumb.jpg)](img/check-epc-answers/v4.jpg)

Shown when Do you have an EPC for this property?: Yes, Provide details later

[![v5](img/check-epc-answers/v5.thumb.jpg)](img/check-epc-answers/v5.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Save and continue

[![v6](img/check-epc-answers/v6.thumb.jpg)](img/check-epc-answers/v6.jpg)

Shown when EPC register search by address: Expired EPC found

[![v7](img/check-epc-answers/v7.thumb.jpg)](img/check-epc-answers/v7.jpg)

Shown when EPC register search by address: Low rated EPC found; You need a registered energy efficiency exemption to let this property: No

[![v8](img/check-epc-answers/v8.thumb.jpg)](img/check-epc-answers/v8.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Save and continue; Is an EPC required to let this property?: No


### Number of households

`number-of-households` · HouseholdStepConfig

[![v1](img/number-of-households/v1.thumb.jpg)](img/number-of-households/v1.jpg)

Shown on the default route

[![v2](img/number-of-households/v2.thumb.jpg)](img/number-of-households/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Number of households (when changing an answer)


### How many people live here in total?

`number-of-people` · TenantsStepConfig

[![v1](img/number-of-people/v1.thumb.jpg)](img/number-of-people/v1.jpg)

Shown on the default route

[![v2](img/number-of-people/v2.thumb.jpg)](img/number-of-people/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Number of households; Number of households: Save and continue (when changing an answer)


### Does the rent include any bills?

`rent-includes-bills` · RentIncludesBillsStepConfig

[![v1](img/rent-includes-bills/v1.thumb.jpg)](img/rent-includes-bills/v1.jpg)

Shown on the default route

[![v2](img/rent-includes-bills/v2.thumb.jpg)](img/rent-includes-bills/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Rent includes bills (when changing an answer)


### Which bills are included?

`bills-included` · BillsIncludedStepConfig

[![v1](img/bills-included/v1.thumb.jpg)](img/bills-included/v1.jpg)

Shown on the default route

[![v2](img/bills-included/v2.thumb.jpg)](img/bills-included/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Rent includes bills; Does the rent include any bills?: Yes (when changing an answer)


### How is the property furnished?

`property-furnished` · FurnishedStatusStepConfig

[![v1](img/property-furnished/v1.thumb.jpg)](img/property-furnished/v1.jpg)

Shown on the default route

[![v2](img/property-furnished/v2.thumb.jpg)](img/property-furnished/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Furniture provided (when changing an answer)


### How often do you charge rent?

`rent-frequency` · RentFrequencyStepConfig

[![v1](img/rent-frequency/v1.thumb.jpg)](img/rent-frequency/v1.jpg)

Shown on the default route

[![v2](img/rent-frequency/v2.thumb.jpg)](img/rent-frequency/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change When rent is paid (when changing an answer)


### Rent charged each month

`rent-amount` · RentAmountStepConfig

[![v1](img/rent-amount/v1.thumb.jpg)](img/rent-amount/v1.jpg)

Shown on the default route

[![v2](img/rent-amount/v2.thumb.jpg)](img/rent-amount/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change When rent is paid; How often do you charge rent?: Monthly (when changing an answer)

[![v3](img/rent-amount/v3.thumb.jpg)](img/rent-amount/v3.jpg)

Shown when How often do you charge rent?: Every 4 weeks

[![v4](img/rent-amount/v4.thumb.jpg)](img/rent-amount/v4.jpg)

Shown when How often do you charge rent?: Weekly

[![v5](img/rent-amount/v5.thumb.jpg)](img/rent-amount/v5.jpg)

Shown when How often do you charge rent?: Other


### Check your answers for: Slate House, PRSDB Square, AA3 1AB

`check-answers` · PropertyRegistrationCyaStepConfig

[![v1](img/check-answers/v1.thumb.jpg)](img/check-answers/v1.jpg)

Shown on the default route

[![v2](img/check-answers/v2.thumb.jpg)](img/check-answers/v2.jpg)

Shown when Who will provide details about how this property is rented out: My letting agent or property manager

[![v3](img/check-answers/v3.thumb.jpg)](img/check-answers/v3.jpg)

Shown when Number of households: Provide this later

[![v4](img/check-answers/v4.thumb.jpg)](img/check-answers/v4.jpg)

Shown when Does the rent include any bills?: No

[![v5](img/check-answers/v5.thumb.jpg)](img/check-answers/v5.jpg)

Shown when What is the property address?: Postcode: ZZ9 9ZZ

[![v6](img/check-answers/v6.thumb.jpg)](img/check-answers/v6.jpg)

Shown when Select your address: Slate House, PRSDB Road, AA3 1AB

[![v7](img/check-answers/v7.thumb.jpg)](img/check-answers/v7.jpg)

Shown when Invite joint landlords: No, I am the only landlord for this property

[![v8](img/check-answers/v8.thumb.jpg)](img/check-answers/v8.jpg)

Shown when Do you own this property?: No

[![v9](img/check-answers/v9.thumb.jpg)](img/check-answers/v9.jpg)

Shown when What kind of ownership do you have?: Leasehold

[![v10](img/check-answers/v10.thumb.jpg)](img/check-answers/v10.jpg)

Shown when Which type of freehold do you have?: Joint tenants

[![v11](img/check-answers/v11.thumb.jpg)](img/check-answers/v11.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does)

[![v12](img/check-answers/v12.thumb.jpg)](img/check-answers/v12.jpg)

Shown when Is this property occupied by tenants?: No


### What is the property address?

`manual-address` · ManualAddressStepConfig

[![v1](img/change_manual-address/v1.thumb.jpg)](img/change_manual-address/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Address; Select your address: I want to manually enter my address (when changing an answer)


### What local council area is this property in?

`local-council` · LocalCouncilStepConfig

[![v1](img/change_local-council/v1.thumb.jpg)](img/change_local-council/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Address (when changing an answer)


### Invite a joint landlord to this property

`invite-another-joint-landlord` · InviteJointLandlordStepConfig

[![v1](img/change_invite-another-joint-landlord/v1.thumb.jpg)](img/change_invite-another-joint-landlord/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations; You’ve added 1 joint landlord: Add another landlord (when changing an answer)


### Are you sure you want to remove jane.smith@example.com?

`remove-joint-landlord` · RemoveJointLandlordAreYouSureStepConfig

[![v1](img/change_remove-joint-landlord/v1.thumb.jpg)](img/change_remove-joint-landlord/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations; You’ve added 1 joint landlord: Remove Joint landlord 1 (when changing an answer)

[![v2](img/change_remove-joint-landlord/v2.thumb.jpg)](img/change_remove-joint-landlord/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations; You’ve added 2 joint landlords: Remove Joint landlord 2 (when changing an answer)


### You’ve added 2 joint landlords

`check-joint-landlords` · CheckJointLandlordsStepConfig

[![v1](img/change_check-joint-landlords/v1.thumb.jpg)](img/change_check-joint-landlords/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Invitations (when changing an answer)


### Add freeholders

`freeholders` · FreeholdersInfoStepConfig

[![v1](img/change_freeholders/v1.thumb.jpg)](img/change_freeholders/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; Do you own this property?: No (when changing an answer)

[![v2](img/change_freeholders/v2.thumb.jpg)](img/change_freeholders/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; Which type of freehold do you have?: Joint tenants (when changing an answer)


### Can you provide this freeholder’s details?

`freeholder-provide-details` · ProvideFreeholderDetailsStepConfig

[![v1](img/change_freeholder-provide-details/v1.thumb.jpg)](img/change_freeholder-provide-details/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property? (when changing an answer)


### What is this freeholder’s name?

`freeholder-name` · FreeholderNameStepConfig

[![v1](img/change_freeholder-name/v1.thumb.jpg)](img/change_freeholder-name/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; Can you provide this freeholder’s details?: Yes (when changing an answer)


### You’ve added 1 freeholder

`freeholders-list` · FreeholdersListStepConfig

[![v1](img/change_freeholders-list/v1.thumb.jpg)](img/change_freeholders-list/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; Can you provide this freeholder’s details?: No (when changing an answer)


### Which contact information can you provide for Jane Smith?

`freeholder-contact-type` · FreeholderContactTypeStepConfig

[![v1](img/change_freeholder-contact-type/v1.thumb.jpg)](img/change_freeholder-contact-type/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property? (when changing an answer)


### Other people in the ownership chain

`anyone-in-ownership-chain` · AnyoneInOwnershipChainStepConfig

[![v1](img/change_anyone-in-ownership-chain/v1.thumb.jpg)](img/change_anyone-in-ownership-chain/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; You’ve added 1 freeholder: Save and continue (when changing an answer)


### Are you sure you want to remove this unknown freeholder?

`remove-freeholder` · ConfirmRemoveFreeholderStepConfig

[![v1](img/change_remove-freeholder/v1.thumb.jpg)](img/change_remove-freeholder/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Do you own this property?; You’ve added 1 freeholder: Remove (when changing an answer)


### Enter a postal address

`correspondence-address/manual-address` · ManualAddressStepConfig

[![v1](img/change_correspondence-address_manual-address/v1.thumb.jpg)](img/change_correspondence-address_manual-address/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Postal address; Select a postal address: I want to manually enter my address (when changing an answer)


### Are you sure you want to change this?

`confirm-change-to-letting-agent` · ConfirmChangeToLettingAgentStepConfig

[![v1](img/change_confirm-change-to-letting-agent/v1.thumb.jpg)](img/change_confirm-change-to-letting-agent/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Who will provide this property’s rental details?; Who will provide details about how this property is rented out: My letting agent or property manager (when changing an answer)


### Allow your letting agent or property manager to provide details

`letting-agent-email` · LettingAgentEmailStepConfig

[![v1](img/change_letting-agent-email/v1.thumb.jpg)](img/change_letting-agent-email/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Who will provide this property’s rental details? (when changing an answer)


### Provide details about property licensing later

`provide-licensing-later` · ProvideLicensingLaterStepConfig

[![v1](img/change_provide-licensing-later/v1.thumb.jpg)](img/change_provide-licensing-later/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Licensing type; Which licence does this property have?: Selective licence, Provide this later (when changing an answer)


### What is your HMO mandatory licence number?

`hmo-mandatory-licence` · HmoMandatoryLicenceStepConfig

[![v1](img/change_hmo-mandatory-licence/v1.thumb.jpg)](img/change_hmo-mandatory-licence/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Licensing type; Which licence does this property have?: House in Multiple Occupation (HMO) mandatory licence, Save and continue (when changing an answer)


### What is your HMO additional licence number?

`hmo-additional-licence` · HmoAdditionalLicenceStepConfig

[![v1](img/change_hmo-additional-licence/v1.thumb.jpg)](img/change_hmo-additional-licence/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Licensing type; Which licence does this property have?: House in Multiple Occupation (HMO) additional licence, Save and continue (when changing an answer)


### Provide these details later

`provide-gas-safety-certificate-later` · ProvideGasCertLaterStepConfig

[![v1](img/change_provide-gas-safety-certificate-later/v1.thumb.jpg)](img/change_provide-gas-safety-certificate-later/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances?; Does the property have a gas supply or any gas appliances?: Yes, Provide this later (when changing an answer)


### You must get a valid gas safety certificate for this property

`gas-safety-certificate-missing` · GasCertMissingStepConfig

[![v1](img/change_gas-safety-certificate-missing/v1.thumb.jpg)](img/change_gas-safety-certificate-missing/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances?; Do you have a gas safety certificate for this property?: No, Save and continue (when changing an answer)


### Are you sure you want to remove validFile.png?

`remove-gas-safety-certificate-upload` · RemoveGasCertUploadStepConfig

[![v1](img/change_remove-gas-safety-certificate-upload/v1.thumb.jpg)](img/change_remove-gas-safety-certificate-upload/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Does the property have a gas supply or any gas appliances?; You’ve uploaded 1 file: Remove validFile.png (when changing an answer)


### Provide your electrical safety certificate later

`provide-electrical-safety-certificate-later` · ProvideElectricalCertLaterStepConfig

[![v1](img/change_provide-electrical-safety-certificate-later/v1.thumb.jpg)](img/change_provide-electrical-safety-certificate-later/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: Electrical Installation Certificate (EIC), Provide this later (when changing an answer)


### What’s the expiry date on the Electrical Installation Condition Report?

`eicr-expiry-date` · EicrExpiryDateStepConfig

[![v1](img/change_eicr-expiry-date/v1.thumb.jpg)](img/change_eicr-expiry-date/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue (when changing an answer)


### You must get a valid electrical safety certificate for this property

`electrical-safety-certificate-missing` · ElectricalCertMissingStepConfig

[![v1](img/change_electrical-safety-certificate-missing/v1.thumb.jpg)](img/change_electrical-safety-certificate-missing/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; Which electrical safety certificate do you have for this property?: None of the above, Save and continue (when changing an answer)


### Upload the Electrical Installation Condition Report (EICR)

`eicr-file-upload` · UploadEicrStepConfig

[![v1](img/change_eicr-file-upload/v1.thumb.jpg)](img/change_eicr-file-upload/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### Are you sure you want to remove validFile.png?

`remove-eic-upload` · RemoveEicUploadStepConfig

[![v1](img/change_remove-eic-upload/v1.thumb.jpg)](img/change_remove-eic-upload/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; You’ve uploaded 1 file: Remove validFile.png (when changing an answer)


### You’ve uploaded 1 file

`check-eicr-uploads` · CheckEicrUploadsStepConfig

[![v1](img/change_check-eicr-uploads/v1.thumb.jpg)](img/change_check-eicr-uploads/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### You’ve uploaded 2 files

`check-eic-uploads` · CheckEicUploadsStepConfig

[![v1](img/change_check-eic-uploads/v1.thumb.jpg)](img/change_check-eic-uploads/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property? (when changing an answer)


### Are you sure you want to remove validFile.png?

`remove-eicr-upload` · RemoveEicrUploadStepConfig

[![v1](img/change_remove-eicr-upload/v1.thumb.jpg)](img/change_remove-eicr-upload/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Which electrical safety certificate do you have for this property?; You’ve uploaded 1 file: Remove validFile.png (when changing an answer)


### Provide your EPC details later

`provide-epc-later` · ProvideEpcLaterStepConfig

[![v1](img/change_provide-epc-later/v1.thumb.jpg)](img/change_provide-epc-later/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change; Do you have an EPC for this property?: Yes, Provide details later (when changing an answer)


### Is an EPC required to let this property?

`is-epc-required` · IsEpcRequiredStepConfig

[![v1](img/change_is-epc-required/v1.thumb.jpg)](img/change_is-epc-required/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change; Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Save and continue (when changing an answer)


### Your property is missing an EPC

`epc-missing` · EpcMissingStepConfig

[![v1](img/change_epc-missing/v1.thumb.jpg)](img/change_epc-missing/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change; Is an EPC required to let this property?: Yes (when changing an answer)


### Why does this property not need an EPC to be let?

`epc-exemption` · EpcExemptionStepConfig

[![v1](img/change_epc-exemption/v1.thumb.jpg)](img/change_epc-exemption/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change; Is an EPC required to let this property?: No (when changing an answer)


### Provide tenancy details later

`provide-tenancy-details-later` · ProvideTenancyDetailsLaterStepConfig

[![v1](img/change_provide-tenancy-details-later/v1.thumb.jpg)](img/change_provide-tenancy-details-later/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Number of households; Number of households: Provide this later (when changing an answer)


### Rent charged every 4 weeks

`rent-amount` · RentAmountStepConfig

[![v1](img/change_rent-amount/v1.thumb.jpg)](img/change_rent-amount/v1.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change When rent is paid; How often do you charge rent?: Every 4 weeks (when changing an answer)

[![v2](img/change_rent-amount/v2.thumb.jpg)](img/change_rent-amount/v2.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change When rent is paid; How often do you charge rent?: Weekly (when changing an answer)

[![v3](img/change_rent-amount/v3.thumb.jpg)](img/change_rent-amount/v3.jpg)

Shown when Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change When rent is paid; How often do you charge rent?: Other (when changing an answer)


### Property fee

`payment-summary` · PaymentSummaryStepConfig

[![v1](img/payment-summary/v1.thumb.jpg)](img/payment-summary/v1.jpg)

Shown on the default route


### Property registered

`/landlord/register-property/confirmation`

[![v1](img/landlord_register-property_confirmation/v1.thumb.jpg)](img/landlord_register-property_confirmation/v1.jpg)

Shown on the default route

[![v2](img/landlord_register-property_confirmation/v2.thumb.jpg)](img/landlord_register-property_confirmation/v2.jpg)

Shown when Who will provide details about how this property is rented out: My letting agent or property manager

[![v3](img/landlord_register-property_confirmation/v3.thumb.jpg)](img/landlord_register-property_confirmation/v3.jpg)

Shown when Number of households: Provide this later

[![v4](img/landlord_register-property_confirmation/v4.thumb.jpg)](img/landlord_register-property_confirmation/v4.jpg)

Shown when What is the property address?: Postcode: ZZ9 9ZZ

[![v5](img/landlord_register-property_confirmation/v5.thumb.jpg)](img/landlord_register-property_confirmation/v5.jpg)

Shown when Select your address: Slate House, PRSDB Road, AA3 1AB

[![v6](img/landlord_register-property_confirmation/v6.thumb.jpg)](img/landlord_register-property_confirmation/v6.jpg)

Shown when Which licence does this property have?: Selective licence, Provide this later

[![v7](img/landlord_register-property_confirmation/v7.thumb.jpg)](img/landlord_register-property_confirmation/v7.jpg)

Shown when Does the property have a gas supply or any gas appliances?: Yes, Provide this later


### Your payment has been declined

`payment-failed` · PaymentFailedStepConfig

[![v1](img/payment-failed/v1.thumb.jpg)](img/payment-failed/v1.jpg)

Shown when GOV.UK Pay payment status: Payment failed

[![v2](img/payment-failed/v2.thumb.jpg)](img/payment-failed/v2.jpg)

Shown when GOV.UK Pay payment status: Payment cancelled


### No matching address in England found for ZZ9 9ZZ and Slate House

`no-address-found` · NoAddressFoundStepConfig

[![v1](img/no-address-found/v1.thumb.jpg)](img/no-address-found/v1.jpg)

Shown when What is the property address?: Postcode: ZZ9 9ZZ


### What is the property address?

`manual-address` · ManualAddressStepConfig

[![v1](img/manual-address/v1.thumb.jpg)](img/manual-address/v1.jpg)

Shown when What is the property address?: Postcode: ZZ9 9ZZ


### What local council area is this property in?

`local-council` · LocalCouncilStepConfig

[![v1](img/local-council/v1.thumb.jpg)](img/local-council/v1.jpg)

Shown when What is the property address?: Postcode: ZZ9 9ZZ

[![v2](img/local-council/v2.thumb.jpg)](img/local-council/v2.jpg)

Shown when What is the property address?: Postcode: ZZ9 9ZZ; Check your answers for: 1 Example Street, 1 Example Street, Exampleton, Example text, AA3 1AB: Change Local council (when changing an answer)


### Invite a joint landlord to this property

`invite-another-joint-landlord` · InviteJointLandlordStepConfig

[![v1](img/invite-another-joint-landlord/v1.thumb.jpg)](img/invite-another-joint-landlord/v1.jpg)

Shown when You’ve added 1 joint landlord: Add another landlord


### Are you sure you want to remove jane.smith@example.com?

`remove-joint-landlord` · RemoveJointLandlordAreYouSureStepConfig

[![v1](img/remove-joint-landlord/v1.thumb.jpg)](img/remove-joint-landlord/v1.jpg)

Shown when You’ve added 1 joint landlord: Remove Joint landlord 1

[![v2](img/remove-joint-landlord/v2.thumb.jpg)](img/remove-joint-landlord/v2.jpg)

Shown when You’ve added 1 joint landlord: Add another landlord; You’ve added 2 joint landlords: Remove Joint landlord 2


### Add freeholders

`freeholders` · FreeholdersInfoStepConfig

[![v1](img/freeholders/v1.thumb.jpg)](img/freeholders/v1.jpg)

Shown when Do you own this property?: No

[![v2](img/freeholders/v2.thumb.jpg)](img/freeholders/v2.jpg)

Shown when Which type of freehold do you have?: Joint tenants


### Can you provide this freeholder’s details?

`freeholder-provide-details` · ProvideFreeholderDetailsStepConfig

[![v1](img/freeholder-provide-details/v1.thumb.jpg)](img/freeholder-provide-details/v1.jpg)

Shown when Do you own this property?: No


### What is this freeholder’s name?

`freeholder-name` · FreeholderNameStepConfig

[![v1](img/freeholder-name/v1.thumb.jpg)](img/freeholder-name/v1.jpg)

Shown when Do you own this property?: No


### Which contact information can you provide for Jane Smith?

`freeholder-contact-type` · FreeholderContactTypeStepConfig

[![v1](img/freeholder-contact-type/v1.thumb.jpg)](img/freeholder-contact-type/v1.jpg)

Shown when Do you own this property?: No


### What is Jane Smith’s email address?

`freeholder-email` · FreeholderEmailStepConfig

[![v1](img/freeholder-email/v1.thumb.jpg)](img/freeholder-email/v1.jpg)

Shown when Do you own this property?: No


### You’ve added 1 freeholder

`freeholders-list` · FreeholdersListStepConfig

[![v1](img/freeholders-list/v1.thumb.jpg)](img/freeholders-list/v1.jpg)

Shown when Do you own this property?: No

[![v2](img/freeholders-list/v2.thumb.jpg)](img/freeholders-list/v2.jpg)

Shown when Which type of freehold do you have?: Joint tenants

[![v3](img/freeholders-list/v3.thumb.jpg)](img/freeholders-list/v3.jpg)

Shown when Do you own this property?: No; Can you provide this freeholder’s details?: No

[![v4](img/freeholders-list/v4.thumb.jpg)](img/freeholders-list/v4.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address

[![v5](img/freeholders-list/v5.thumb.jpg)](img/freeholders-list/v5.jpg)

Shown when Do you own this property?: No; You’ve added 1 freeholder: Add another freeholder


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


### Are you sure you want to remove Jane Smith?

`remove-property-manager` · RemovePropertyManagerStepConfig

[![v1](img/remove-property-manager/v1.thumb.jpg)](img/remove-property-manager/v1.jpg)

Shown when You’ve added a property manager: Remove

[![v2](img/remove-property-manager/v2.thumb.jpg)](img/remove-property-manager/v2.jpg)

Shown when Property manager: No, I manage this property (or another joint landlord does); Check your answers for: Slate House, PRSDB Square, AA3 1AB: Change Are you using a property manager?; You’ve added a property manager: Remove (when changing an answer)


### No matching address in England or Wales found for ZZ9 9ZZ and Slate House

`correspondence-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/correspondence-address_no-address-found/v1.thumb.jpg)](img/correspondence-address_no-address-found/v1.jpg)

Shown when Where the council should send post about this property: Postcode: ZZ9 9ZZ


### Enter a postal address

`correspondence-address/manual-address` · ManualAddressStepConfig

[![v1](img/correspondence-address_manual-address/v1.thumb.jpg)](img/correspondence-address_manual-address/v1.jpg)

Shown when Where the council should send post about this property: Postcode: ZZ9 9ZZ


### Allow your letting agent or property manager to provide details

`letting-agent-email` · LettingAgentEmailStepConfig

[![v1](img/letting-agent-email/v1.thumb.jpg)](img/letting-agent-email/v1.jpg)

Shown when Who will provide details about how this property is rented out: My letting agent or property manager


### Provide details about property licensing later

`provide-licensing-later` · ProvideLicensingLaterStepConfig

[![v1](img/provide-licensing-later/v1.thumb.jpg)](img/provide-licensing-later/v1.jpg)

Shown when Which licence does this property have?: Selective licence, Provide this later


### What is your HMO mandatory licence number?

`hmo-mandatory-licence` · HmoMandatoryLicenceStepConfig

[![v1](img/hmo-mandatory-licence/v1.thumb.jpg)](img/hmo-mandatory-licence/v1.jpg)

Shown when Which licence does this property have?: House in Multiple Occupation (HMO) mandatory licence, Save and continue


### What is your HMO additional licence number?

`hmo-additional-licence` · HmoAdditionalLicenceStepConfig

[![v1](img/hmo-additional-licence/v1.thumb.jpg)](img/hmo-additional-licence/v1.jpg)

Shown when Which licence does this property have?: House in Multiple Occupation (HMO) additional licence, Save and continue


### Provide these details later

`provide-gas-safety-certificate-later` · ProvideGasCertLaterStepConfig

[![v1](img/provide-gas-safety-certificate-later/v1.thumb.jpg)](img/provide-gas-safety-certificate-later/v1.jpg)

Shown when Does the property have a gas supply or any gas appliances?: Yes, Provide this later


### You must get a valid gas safety certificate for this property

`gas-safety-certificate-missing` · GasCertMissingStepConfig

[![v1](img/gas-safety-certificate-missing/v1.thumb.jpg)](img/gas-safety-certificate-missing/v1.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Save and continue


### This gas safety certificate has expired

`gas-safety-certificate-expired` · GasCertExpiredStepConfig

[![v1](img/gas-safety-certificate-expired/v1.thumb.jpg)](img/gas-safety-certificate-expired/v1.jpg)

Shown when When was this certificate issued?: Date: 7 December 2027


### Are you sure you want to remove validFile.png?

`remove-gas-safety-certificate-upload` · RemoveGasCertUploadStepConfig

[![v1](img/remove-gas-safety-certificate-upload/v1.thumb.jpg)](img/remove-gas-safety-certificate-upload/v1.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png


### Provide your electrical safety certificate later

`provide-electrical-safety-certificate-later` · ProvideElectricalCertLaterStepConfig

[![v1](img/provide-electrical-safety-certificate-later/v1.thumb.jpg)](img/provide-electrical-safety-certificate-later/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Certificate (EIC), Provide this later


### What’s the expiry date on the Electrical Installation Condition Report?

`eicr-expiry-date` · EicrExpiryDateStepConfig

[![v1](img/eicr-expiry-date/v1.thumb.jpg)](img/eicr-expiry-date/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue


### Upload the Electrical Installation Condition Report (EICR)

`eicr-file-upload` · UploadEicrStepConfig

[![v1](img/eicr-file-upload/v1.thumb.jpg)](img/eicr-file-upload/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue


### You’ve uploaded 1 file

`check-eicr-uploads` · CheckEicrUploadsStepConfig

[![v1](img/check-eicr-uploads/v1.thumb.jpg)](img/check-eicr-uploads/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue

[![v2](img/check-eicr-uploads/v2.thumb.jpg)](img/check-eicr-uploads/v2.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue; You’ve uploaded 1 file: Upload another file

[![v3](img/check-eicr-uploads/v3.thumb.jpg)](img/check-eicr-uploads/v3.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue; You’ve uploaded 1 file: Remove validFile.png

[![v4](img/check-eicr-uploads/v4.thumb.jpg)](img/check-eicr-uploads/v4.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue; You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Upload another file

[![v5](img/check-eicr-uploads/v5.thumb.jpg)](img/check-eicr-uploads/v5.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue; You’ve uploaded 1 file: Upload another file; You’ve uploaded 2 files: Remove validFile.png


### You must get a valid electrical safety certificate for this property

`electrical-safety-certificate-missing` · ElectricalCertMissingStepConfig

[![v1](img/electrical-safety-certificate-missing/v1.thumb.jpg)](img/electrical-safety-certificate-missing/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: None of the above, Save and continue


### You need a different electrical safety certificate

`eic-expired` · EicExpiredStepConfig

[![v1](img/eic-expired/v1.thumb.jpg)](img/eic-expired/v1.jpg)

Shown when What’s the issue date on the Electrical Installation Certificate (EIC)?: Date: 7 December 2015


### Are you sure you want to remove validFile.png?

`remove-eic-upload` · RemoveEicUploadStepConfig

[![v1](img/remove-eic-upload/v1.thumb.jpg)](img/remove-eic-upload/v1.jpg)

Shown when You’ve uploaded 1 file: Remove validFile.png


### Check this EPC

`check-epc-details` · ConfirmEpcRetrievedByUprnStepConfig

[![v1](img/check-epc-details/v1.thumb.jpg)](img/check-epc-details/v1.jpg)

Shown when EPC register search by address: EPC found


### Confirm when the current tenancy began

`epc-in-date-at-start-of-tenancy-check` · EpcInDateAtStartOfTenancyCheckStepConfig

[![v1](img/epc-in-date-at-start-of-tenancy-check/v1.thumb.jpg)](img/epc-in-date-at-start-of-tenancy-check/v1.jpg)

Shown when EPC register search by address: Expired EPC found


### You need a registered energy efficiency exemption to let this property

`has-mees-exemption` · HasMeesExemptionStepConfig

[![v1](img/has-mees-exemption/v1.thumb.jpg)](img/has-mees-exemption/v1.jpg)

Shown when EPC register search by address: Low rated EPC found


### Which energy efficiency exemption did you register for this property?

`mees-exemption` · MeesExemptionStepConfig

[![v1](img/mees-exemption/v1.thumb.jpg)](img/mees-exemption/v1.jpg)

Shown when EPC register search by address: Low rated EPC found


### Provide your EPC details later

`provide-epc-later` · ProvideEpcLaterStepConfig

[![v1](img/provide-epc-later/v1.thumb.jpg)](img/provide-epc-later/v1.jpg)

Shown when Do you have an EPC for this property?: Yes, Provide details later


### Is an EPC required to let this property?

`is-epc-required` · IsEpcRequiredStepConfig

[![v1](img/is-epc-required/v1.thumb.jpg)](img/is-epc-required/v1.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Save and continue


### Your property is missing an EPC

`epc-missing` · EpcMissingStepConfig

[![v1](img/epc-missing/v1.thumb.jpg)](img/epc-missing/v1.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Save and continue

[![v2](img/epc-missing/v2.thumb.jpg)](img/epc-missing/v2.jpg)

Shown when Is this property occupied by tenants?: No; EPC register search by certificate number: Certificate not found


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

[![v2](img/epc-expired/v2.thumb.jpg)](img/epc-expired/v2.jpg)

Shown when Is this property occupied by tenants?: No; EPC register search by address: Expired EPC found


### Provide tenancy details later

`provide-tenancy-details-later` · ProvideTenancyDetailsLaterStepConfig

[![v1](img/provide-tenancy-details-later/v1.thumb.jpg)](img/provide-tenancy-details-later/v1.jpg)

Shown when Number of households: Provide this later


### Your payment is processing

`payment-return` · PaymentReturnStepConfig

[![v1](img/payment-return/v1.thumb.jpg)](img/payment-return/v1.jpg)

Shown when GOV.UK Pay payment status: Payment still processing


### Does Jane Smith have a contact address in the UK?

`freeholder-address/address-in-uk` · AddressInUkStepConfig

[![v1](img/freeholder-address_address-in-uk/v1.thumb.jpg)](img/freeholder-address_address-in-uk/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### What is Jane Smith’s contact address?

`freeholder-address/lookup-address` · LookupAddressStepConfig

[![v1](img/freeholder-address_lookup-address/v1.thumb.jpg)](img/freeholder-address_lookup-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### Select Jane Smith’s contact address

`freeholder-address/select-address` · SelectAddressStepConfig

[![v1](img/freeholder-address_select-address/v1.thumb.jpg)](img/freeholder-address_select-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address


### Are you sure you want to remove Jane Smith?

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


### This electrical safety certificate has expired

`eicr-expired` · EicrExpiredStepConfig

[![v1](img/eicr-expired/v1.thumb.jpg)](img/eicr-expired/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue; What’s the expiry date on the Electrical Installation Condition Report?: Date: 7 November 2026


### Are you sure you want to remove validFile.png?

`remove-eicr-upload` · RemoveEicrUploadStepConfig

[![v1](img/remove-eicr-upload/v1.thumb.jpg)](img/remove-eicr-upload/v1.jpg)

Shown when Which electrical safety certificate do you have for this property?: Electrical Installation Condition Report (EICR), Save and continue; You’ve uploaded 1 file: Remove validFile.png


### This property does not meet energy efficiency requirements for letting

`low-energy-rating` · LowEnergyRatingStepConfig

[![v1](img/low-energy-rating/v1.thumb.jpg)](img/low-energy-rating/v1.jpg)

Shown when EPC register search by address: Low rated EPC found; You need a registered energy efficiency exemption to let this property: No


### Why does this property not need an EPC to be let?

`epc-exemption` · EpcExemptionStepConfig

[![v1](img/epc-exemption/v1.thumb.jpg)](img/epc-exemption/v1.jpg)

Shown when Do you have an EPC for this property?: No (for example, the property does not require an EPC to be let), Save and continue; Is an EPC required to let this property?: No


### What is Jane Smith’s contact address?

`freeholder-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/freeholder-address_non-uk-address/v1.thumb.jpg)](img/freeholder-address_non-uk-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; Does Jane Smith have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and Slate House

`freeholder-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/freeholder-address_no-address-found/v1.thumb.jpg)](img/freeholder-address_no-address-found/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### What is Jane Smith’s contact address?

`freeholder-address/manual-address` · ManualAddressStepConfig

[![v1](img/freeholder-address_manual-address/v1.thumb.jpg)](img/freeholder-address_manual-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### What is Jane Smith’s contact address?

`superior-landlord-address/non-uk-address` · ManualAddressStepConfig

[![v1](img/superior-landlord-address_non-uk-address/v1.thumb.jpg)](img/superior-landlord-address_non-uk-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; Does Jane Smith have a contact address in the UK?: No


### No matching address in the UK found for ZZ9 9ZZ and Slate House

`superior-landlord-address/no-address-found` · NoAddressFoundStepConfig

[![v1](img/superior-landlord-address_no-address-found/v1.thumb.jpg)](img/superior-landlord-address_no-address-found/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### What is Jane Smith’s contact address?

`superior-landlord-address/manual-address` · ManualAddressStepConfig

[![v1](img/superior-landlord-address_manual-address/v1.thumb.jpg)](img/superior-landlord-address_manual-address/v1.jpg)

Shown when Do you own this property?: No; Which contact information can you provide for Jane Smith?: Postal address; What is Jane Smith’s contact address?: Postcode: ZZ9 9ZZ


### Confirm missing compliance certificates

`confirm-missing-compliance` · ConfirmMissingComplianceStepConfig

[![v1](img/confirm-missing-compliance/v1.thumb.jpg)](img/confirm-missing-compliance/v1.jpg)

Shown when Do you have a gas safety certificate for this property?: No, Save and continue

