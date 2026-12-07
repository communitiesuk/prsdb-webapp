# Site map: landlord and public pages

Generated 2026-12-07T17:12:13.264782400Z at commit `bab19afe0`. Feature flags: failover-test-endpoints=false, subject-identifier-page=true, pdjb-939-property-registration-phase-three=true, pdjb-1664-password-benchmark-endpoint=false, pdjb-238-gatling-post-endpoint=false, pdjb-1009-payments=true, pdjb-1210-multi-user-organisations=true, pdjb-1894-gas-certificate-14-month-expiry=true, pdjb-955-associated-parties=true, pdjb-1666-eic-issue-date=true, pdjb-973-asynchronous-email-sending=true, pdjb-844-active-inactive=true, pdjb-1878-international-addresses=true, pdjb-2227-passphrase-sms=true, pdjb-2227-passphrase-email=true, pdjb-1899-act-as-landlord=false.

Open `index.html` for the interactive map. `report.md` lists gaps and errors.

```mermaid
flowchart TD
    journeyStart(("Start"))
    n0{{"Every page: header and footer"}}
    n1["Register your rental property"]
    n2["Cookies"]
    n3["Privacy notice"]
    n4["You have been signed out"]
    n5["Dashboard (7 variants)"]
    n6["Outstanding actions (4 variants)"]
    n7["Incomplete properties (3 variants)"]
    n8["Delete an incomplete property (2 variants)"]
    n9["Your details (33 variants)"]
    n10["Property details (39 variants)"]
    n11["Team members (3 variants)"]
    n12["Are you sure you want to log out?"]
    n13["Page not found"]
    n14["You do not have permission to access this page"]
    n15["Sorry, there is a problem with the service"]
    n16["Check your answers error"]
    n17["Update conflict"]
    n18["The file you selected was too large"]
    n19[["Register as a landlord"]]
    n20[["Register a property"]]
    n21[["Update the number of bedrooms"]]
    n22[["Update the correspondence address"]]
    n23[["Update the correspondence email address"]]
    n24[["Update electrical safety"]]
    n25[["Update the energy performance certificate"]]
    n26[["Update the furnished status"]]
    n27[["Update gas safety"]]
    n28[["Update households and tenants"]]
    n29[["Invite a joint landlord"]]
    n30[["Update whether the property is occupied"]]
    n31[["Update the rent frequency and amount"]]
    n32[["Update whether rent includes bills"]]
    n33[["Update tenancy details"]]
    n34[["Update licensing"]]
    n35[["Update a property's freeholders"]]
    n36[["Update a property's ownership"]]
    n37[["Update a property's manager"]]
    n38[["Update a property's superior landlords"]]
    n39[["Update your name"]]
    n40[["Update your date of birth"]]
    n41[["Update your email address"]]
    n42[["Update your phone number"]]
    n43[["Update your address"]]
    n44[["Update the organisation name"]]
    n45[["Update the organisation address"]]
    n46[["Update the organisation email address"]]
    n47[["Update the organisation phone number"]]
    n48[["Update the organisation type"]]
    n49[["Update whether the organisation is a registered charity"]]
    n50[["Update whether the organisation is registered with Companies House"]]
    n51[["Update the organisation's main contact"]]
    n52[["Update the lead trustee"]]
    n53[["Update the governing body"]]
    n54[["Cancel a joint landlord invitation"]]
    n55[["Delegate a property to a letting agent"]]
    n56[["Remove a property's letting agent"]]
    n57[["Deactivate a property"]]
    n58[["Reactivate a property"]]
    n59[["Leave a property you jointly own"]]
    n60[["Invite a team member"]]
    n61[["Change a team member's access level"]]
    n62[["Cancel a team member invitation"]]
    journeyStart -->|"Signed in"| n5
    journeyStart -->|"Signed out"| n1
    n1 -->|"Start now"| n19
    n0 -->|"Cookies"| n2
    n0 -->|"Sign out"| n12
    n5 -->|"View incomplete property details / Incomplete property details"| n7
    n5 -->|"View outstanding actions / Outstanding actions"| n6
    n5 -->|"Register a property / register a property"| n20
    n5 -->|"View your property records / View your landlord record"| n9
    n0 -->|"Manage team members"| n11
    n0 -->|"Dashboard"| n5
    n6 -->|"Go to property"| n10
    n7 -->|"Continue / register a new property"| n20
    n7 -->|"Delete"| n8
    n7 -->|"view registered properties"| n9
    n9 -->|"Change Email address"| n41
    n9 -->|"Change Telephone number"| n42
    n9 -->|"Change Home address"| n43
    n9 -->|"1, Example Road, EG1 1AA / 4 Imaginary Street / 5 Pretend Crescent and 63 more"| n10
    n9 -->|"Register a property / register a property"| n20
    n9 -->|"Change Name"| n39
    n9 -->|"Change Date of birth"| n40
    n9 -->|"Change Organisation name"| n44
    n9 -->|"Change Organisation address"| n45
    n9 -->|"Change Organisation email"| n46
    n9 -->|"Change Organisation phone"| n47
    n9 -->|"Change Organisation type"| n48
    n9 -->|"Change Registered charity"| n49
    n9 -->|"Change Registered with Companies House"| n50
    n9 -->|"Change"| n51
    n9 -->|"Change"| n52
    n9 -->|"Add, change or remove members of your governing body"| n53
    n10 -->|"Deactivate this property"| n57
    n10 -->|"Remove your letting agent or property manager"| n56
    n10 -->|"Change Number of bedrooms"| n21
    n10 -->|"Change Contact email address"| n23
    n10 -->|"Change Contact address"| n22
    n10 -->|"Change Is this property occupied by tenants?"| n30
    n10 -->|"Change Licensing / Change Licensing type"| n34
    n10 -->|"Change Number of households"| n28
    n10 -->|"Change Rent includes bills"| n32
    n10 -->|"Change Furniture provided"| n26
    n10 -->|"Change When rent is paid"| n31
    n10 -->|"invite them to join the property / Send a new email invitation"| n29
    n10 -->|"Change Do you own this property? / Change Ownership type / Change Freehold type"| n36
    n10 -->|"Add, change or remove freeholders"| n35
    n10 -->|"Change Is there anyone else in the property’s ownership chain? / Add, change or remove people in the ownership chain"| n38
    n10 -->|"Change Are you using a property manager? / Add, change or remove the property manager"| n37
    n10 -->|"Change"| n27
    n10 -->|"Change"| n24
    n10 -->|"Change"| n25
    n10 -->|"Allow your letting agent or property manager to update details"| n55
    n10 -->|"Change Tenancy"| n33
    n10 -->|"Remove me"| n59
    n10 -->|"Cancel invitation"| n54
    n10 -->|"Reactivate this property"| n58
    n11 -->|"Invite a team member"| n60
    n11 -->|"Change Administrator 1 / Change Administrator 2 / Change Editor 1"| n61
    n11 -->|"Cancel Invitation 1 / Cancel Invitation 2 / Cancel Invitation 3"| n62
    classDef gap fill:#f3f2f1,stroke:#b1b4b6,stroke-dasharray: 5 5,color:#505a5f
    classDef decision fill:#fff7bf,stroke:#b58840
    classDef terminal fill:#cce2d8,stroke:#00703c
    classDef change stroke:#1d70b8,stroke-width:3px
    classDef journey fill:#d2e2f1,stroke:#1d70b8,stroke-width:2px
    classDef shared fill:#f3f2f1,stroke:#505a5f
    classDef startNode fill:#00703c,stroke:#00703c,color:#ffffff
    classDef entryPoint stroke:#00703c,stroke-width:4px
    class journeyStart startNode
    class n0 shared
    class n1 entryPoint
    class n5 entryPoint
    class n19 journey
    class n20 journey
    class n21 journey
    class n22 journey
    class n23 journey
    class n24 journey
    class n25 journey
    class n26 journey
    class n27 journey
    class n28 journey
    class n29 journey
    class n30 journey
    class n31 journey
    class n32 journey
    class n33 journey
    class n34 journey
    class n35 journey
    class n36 journey
    class n37 journey
    class n38 journey
    class n39 journey
    class n40 journey
    class n41 journey
    class n42 journey
    class n43 journey
    class n44 journey
    class n45 journey
    class n46 journey
    class n47 journey
    class n48 journey
    class n49 journey
    class n50 journey
    class n51 journey
    class n52 journey
    class n53 journey
    class n54 journey
    class n55 journey
    class n56 journey
    class n57 journey
    class n58 journey
    class n59 journey
    class n60 journey
    class n61 journey
    class n62 journey
```

## Pages

### Every page: header and footer



_Not reached by the generator._

### Register your rental property

`/landlord/register-as-a-landlord/start`

[![v1](img/registrationStart/v1.thumb.jpg)](img/registrationStart/v1.jpg)

Shown when Data: Signed out


### Cookies

`/cookies`

[![v1](img/cookies/v1.thumb.jpg)](img/cookies/v1.jpg)

Shown when Data: Signed out


### Privacy notice

`/landlord/privacy-notice`

[![v1](img/privacyNotice/v1.thumb.jpg)](img/privacyNotice/v1.jpg)

Shown when Data: Signed out


### You have been signed out

`/signout`

[![v1](img/signedOut/v1.thumb.jpg)](img/signedOut/v1.jpg)

Shown when Data: Signed out


### Dashboard

`/landlord/dashboard`

[![v1](img/dashboard/v1.thumb.jpg)](img/dashboard/v1.jpg)

Shown when Data: Individual landlord with properties

[![v2](img/dashboard/v2.thumb.jpg)](img/dashboard/v2.jpg)

Shown when Data: Landlord has no properties

[![v3](img/dashboard/v3.thumb.jpg)](img/dashboard/v3.jpg)

Shown when Data: Landlord has incomplete properties

[![v4](img/dashboard/v4.thumb.jpg)](img/dashboard/v4.jpg)

Shown when Data: Compliance actions outstanding

[![v5](img/dashboard/v5.thumb.jpg)](img/dashboard/v5.jpg)

Shown when Data: Property details outstanding

[![v6](img/dashboard/v6.thumb.jpg)](img/dashboard/v6.jpg)

Shown when Data: Organisation admin

[![v7](img/dashboard/v7.thumb.jpg)](img/dashboard/v7.jpg)

Shown when Data: Inactive landlord


### Outstanding actions

`/landlord/outstanding-actions`

[![v1](img/outstandingActions/v1.thumb.jpg)](img/outstandingActions/v1.jpg)

Shown when Data: Individual landlord with properties

[![v2](img/outstandingActions/v2.thumb.jpg)](img/outstandingActions/v2.jpg)

Shown when Data: Landlord has no properties

[![v3](img/outstandingActions/v3.thumb.jpg)](img/outstandingActions/v3.jpg)

Shown when Data: Compliance actions outstanding

[![v4](img/outstandingActions/v4.thumb.jpg)](img/outstandingActions/v4.jpg)

Shown when Data: Property details outstanding


### Incomplete properties

`/landlord/incomplete-properties`

[![v1](img/incompleteProperties/v1.thumb.jpg)](img/incompleteProperties/v1.jpg)

Shown when Data: Individual landlord with properties

[![v2](img/incompleteProperties/v2.thumb.jpg)](img/incompleteProperties/v2.jpg)

Shown when Data: Landlord has no properties

[![v3](img/incompleteProperties/v3.thumb.jpg)](img/incompleteProperties/v3.jpg)

Shown when Data: Landlord has incomplete properties


### Delete an incomplete property

`/landlord/delete-incomplete-property`

[![v1](img/deleteIncompleteProperty/v1.thumb.jpg)](img/deleteIncompleteProperty/v1.jpg)

Shown when Data: Individual landlord with properties

[![v2](img/deleteIncompleteProperty/v2.thumb.jpg)](img/deleteIncompleteProperty/v2.jpg)

Shown when Data: Landlord has incomplete properties


### Your details

`/landlord/landlord-details`

[![v1](img/yourDetails/v1.thumb.jpg)](img/yourDetails/v1.jpg)

Shown when Data: Individual landlord with properties; Tab: Personal details

[![v2](img/yourDetails/v2.thumb.jpg)](img/yourDetails/v2.jpg)

Shown when Data: Individual landlord with properties; Tab: Active properties (52)

[![v3](img/yourDetails/v3.thumb.jpg)](img/yourDetails/v3.jpg)

Shown when Data: Individual landlord with properties; Tab: Deactivated properties (4)

[![v4](img/yourDetails/v4.thumb.jpg)](img/yourDetails/v4.jpg)

Shown when Data: Landlord has no properties; Tab: Personal details

[![v5](img/yourDetails/v5.thumb.jpg)](img/yourDetails/v5.jpg)

Shown when Data: Landlord has no properties; Tab: Active properties (0)

[![v6](img/yourDetails/v6.thumb.jpg)](img/yourDetails/v6.jpg)

Shown when Data: Landlord has no properties; Tab: Deactivated properties (0)

[![v7](img/yourDetails/v7.thumb.jpg)](img/yourDetails/v7.jpg)

Shown when Data: Landlord has incomplete properties; Tab: Personal details

[![v8](img/yourDetails/v8.thumb.jpg)](img/yourDetails/v8.jpg)

Shown when Data: Landlord has incomplete properties; Tab: Active properties (0)

[![v9](img/yourDetails/v9.thumb.jpg)](img/yourDetails/v9.jpg)

Shown when Data: Landlord has incomplete properties; Tab: Deactivated properties (0)

[![v10](img/yourDetails/v10.thumb.jpg)](img/yourDetails/v10.jpg)

Shown when Data: Compliance actions outstanding; Tab: Personal details

[![v11](img/yourDetails/v11.thumb.jpg)](img/yourDetails/v11.jpg)

Shown when Data: Compliance actions outstanding; Tab: Active properties (6)

[![v12](img/yourDetails/v12.thumb.jpg)](img/yourDetails/v12.jpg)

Shown when Data: Compliance actions outstanding; Tab: Deactivated properties (0)

[![v13](img/yourDetails/v13.thumb.jpg)](img/yourDetails/v13.jpg)

Shown when Data: Property details outstanding; Tab: Personal details

[![v14](img/yourDetails/v14.thumb.jpg)](img/yourDetails/v14.jpg)

Shown when Data: Property details outstanding; Tab: Active properties (4)

[![v15](img/yourDetails/v15.thumb.jpg)](img/yourDetails/v15.jpg)

Shown when Data: Property details outstanding; Tab: Deactivated properties (0)

[![v16](img/yourDetails/v16.thumb.jpg)](img/yourDetails/v16.jpg)

Shown when Data: Identity not verified; Tab: Personal details

[![v17](img/yourDetails/v17.thumb.jpg)](img/yourDetails/v17.jpg)

Shown when Data: Identity not verified; Tab: Active properties (52)

[![v18](img/yourDetails/v18.thumb.jpg)](img/yourDetails/v18.jpg)

Shown when Data: Identity not verified; Tab: Deactivated properties (4)

[![v19](img/yourDetails/v19.thumb.jpg)](img/yourDetails/v19.jpg)

Shown when Data: Organisation admin; Tab: Organisation details

[![v20](img/yourDetails/v20.thumb.jpg)](img/yourDetails/v20.jpg)

Shown when Data: Organisation admin; Tab: Organisation contacts

[![v21](img/yourDetails/v21.thumb.jpg)](img/yourDetails/v21.jpg)

Shown when Data: Organisation admin; Tab: Active properties (2)

[![v22](img/yourDetails/v22.thumb.jpg)](img/yourDetails/v22.jpg)

Shown when Data: Organisation admin; Tab: Deactivated properties (0)

[![v23](img/yourDetails/v23.thumb.jpg)](img/yourDetails/v23.jpg)

Shown when Data: Organisation editor; Tab: Organisation details

[![v24](img/yourDetails/v24.thumb.jpg)](img/yourDetails/v24.jpg)

Shown when Data: Organisation editor; Tab: Organisation contacts

[![v25](img/yourDetails/v25.thumb.jpg)](img/yourDetails/v25.jpg)

Shown when Data: Organisation editor; Tab: Active properties (2)

[![v26](img/yourDetails/v26.thumb.jpg)](img/yourDetails/v26.jpg)

Shown when Data: Organisation editor; Tab: Deactivated properties (0)

[![v27](img/yourDetails/v27.thumb.jpg)](img/yourDetails/v27.jpg)

Shown when Data: Organisation is a trust; Tab: Organisation details

[![v28](img/yourDetails/v28.thumb.jpg)](img/yourDetails/v28.jpg)

Shown when Data: Organisation is a trust; Tab: Organisation contacts

[![v29](img/yourDetails/v29.thumb.jpg)](img/yourDetails/v29.jpg)

Shown when Data: Organisation is a trust; Tab: Active properties (2)

[![v30](img/yourDetails/v30.thumb.jpg)](img/yourDetails/v30.jpg)

Shown when Data: Organisation is a trust; Tab: Deactivated properties (0)

[![v31](img/yourDetails/v31.thumb.jpg)](img/yourDetails/v31.jpg)

Shown when Data: Inactive landlord; Tab: Personal details

[![v32](img/yourDetails/v32.thumb.jpg)](img/yourDetails/v32.jpg)

Shown when Data: Inactive landlord; Tab: Active properties (0)

[![v33](img/yourDetails/v33.thumb.jpg)](img/yourDetails/v33.jpg)

Shown when Data: Inactive landlord; Tab: Deactivated properties (0)


### Property details

`/landlord/property-details/{propertyOwnershipId}`

[![v1](img/propertyDetails/v1.thumb.jpg)](img/propertyDetails/v1.jpg)

Shown when Data: Individual landlord with properties; Tab: Property and tenancy details

[![v2](img/propertyDetails/v2.thumb.jpg)](img/propertyDetails/v2.jpg)

Shown when Data: Individual landlord with properties; Tab: People responsible for this property

[![v3](img/propertyDetails/v3.thumb.jpg)](img/propertyDetails/v3.jpg)

Shown when Data: Individual landlord with properties; Tab: Compliance information

[![v4](img/propertyDetails/v4.thumb.jpg)](img/propertyDetails/v4.jpg)

Shown when Data: Compliance actions outstanding; Tab: Property and tenancy details

[![v5](img/propertyDetails/v5.thumb.jpg)](img/propertyDetails/v5.jpg)

Shown when Data: Compliance actions outstanding; Tab: People responsible for this property

[![v6](img/propertyDetails/v6.thumb.jpg)](img/propertyDetails/v6.jpg)

Shown when Data: Compliance actions outstanding; Tab: Compliance information

[![v7](img/propertyDetails/v7.thumb.jpg)](img/propertyDetails/v7.jpg)

Shown when Data: Property details outstanding; Tab: Property and tenancy details

[![v8](img/propertyDetails/v8.thumb.jpg)](img/propertyDetails/v8.jpg)

Shown when Data: Property details outstanding; Tab: People responsible for this property

[![v9](img/propertyDetails/v9.thumb.jpg)](img/propertyDetails/v9.jpg)

Shown when Data: Property details outstanding; Tab: Compliance information

[![v10](img/propertyDetails/v10.thumb.jpg)](img/propertyDetails/v10.jpg)

Shown when Data: Organisation admin; Tab: Property and tenancy details

[![v11](img/propertyDetails/v11.thumb.jpg)](img/propertyDetails/v11.jpg)

Shown when Data: Organisation admin; Tab: People responsible for this property

[![v12](img/propertyDetails/v12.thumb.jpg)](img/propertyDetails/v12.jpg)

Shown when Data: Organisation admin; Tab: Compliance information

[![v13](img/propertyDetails/v13.thumb.jpg)](img/propertyDetails/v13.jpg)

Shown when Data: Property is jointly owned; Tab: Property and tenancy details

[![v14](img/propertyDetails/v14.thumb.jpg)](img/propertyDetails/v14.jpg)

Shown when Data: Property is jointly owned; Tab: People responsible for this property

[![v15](img/propertyDetails/v15.thumb.jpg)](img/propertyDetails/v15.jpg)

Shown when Data: Property is jointly owned; Tab: Compliance information

[![v16](img/propertyDetails/v16.thumb.jpg)](img/propertyDetails/v16.jpg)

Shown when Data: Property is vacant; Tab: Property and tenancy details

[![v17](img/propertyDetails/v17.thumb.jpg)](img/propertyDetails/v17.jpg)

Shown when Data: Property is vacant; Tab: People responsible for this property

[![v18](img/propertyDetails/v18.thumb.jpg)](img/propertyDetails/v18.jpg)

Shown when Data: Property is vacant; Tab: Compliance information

[![v19](img/propertyDetails/v19.thumb.jpg)](img/propertyDetails/v19.jpg)

Shown when Data: Property has a licence; Tab: Property and tenancy details

[![v20](img/propertyDetails/v20.thumb.jpg)](img/propertyDetails/v20.jpg)

Shown when Data: Property has a licence; Tab: People responsible for this property

[![v21](img/propertyDetails/v21.thumb.jpg)](img/propertyDetails/v21.jpg)

Shown when Data: Property has a licence; Tab: Compliance information

[![v22](img/propertyDetails/v22.thumb.jpg)](img/propertyDetails/v22.jpg)

Shown when Data: Tenancy details provided later; Tab: Property and tenancy details

[![v23](img/propertyDetails/v23.thumb.jpg)](img/propertyDetails/v23.jpg)

Shown when Data: Tenancy details provided later; Tab: People responsible for this property

[![v24](img/propertyDetails/v24.thumb.jpg)](img/propertyDetails/v24.jpg)

Shown when Data: Tenancy details provided later; Tab: Compliance information

[![v25](img/propertyDetails/v25.thumb.jpg)](img/propertyDetails/v25.jpg)

Shown when Data: Property has a pending joint landlord invitation; Tab: Property and tenancy details

[![v26](img/propertyDetails/v26.thumb.jpg)](img/propertyDetails/v26.jpg)

Shown when Data: Property has a pending joint landlord invitation; Tab: People responsible for this property

[![v27](img/propertyDetails/v27.thumb.jpg)](img/propertyDetails/v27.jpg)

Shown when Data: Property has a pending joint landlord invitation; Tab: Compliance information

[![v28](img/propertyDetails/v28.thumb.jpg)](img/propertyDetails/v28.jpg)

Shown when Data: Property has a property manager; Tab: Property and tenancy details

[![v29](img/propertyDetails/v29.thumb.jpg)](img/propertyDetails/v29.jpg)

Shown when Data: Property has a property manager; Tab: People responsible for this property

[![v30](img/propertyDetails/v30.thumb.jpg)](img/propertyDetails/v30.jpg)

Shown when Data: Property has a property manager; Tab: Compliance information

[![v31](img/propertyDetails/v31.thumb.jpg)](img/propertyDetails/v31.jpg)

Shown when Data: Property has a letting agent; Tab: Property and tenancy details

[![v32](img/propertyDetails/v32.thumb.jpg)](img/propertyDetails/v32.jpg)

Shown when Data: Property has a letting agent; Tab: People responsible for this property

[![v33](img/propertyDetails/v33.thumb.jpg)](img/propertyDetails/v33.jpg)

Shown when Data: Property has a letting agent; Tab: Compliance information

[![v34](img/propertyDetails/v34.thumb.jpg)](img/propertyDetails/v34.jpg)

Shown when Data: Property is deactivated; Tab: Property and tenancy details

[![v35](img/propertyDetails/v35.thumb.jpg)](img/propertyDetails/v35.jpg)

Shown when Data: Property is deactivated; Tab: People responsible for this property

[![v36](img/propertyDetails/v36.thumb.jpg)](img/propertyDetails/v36.jpg)

Shown when Data: Property is deactivated; Tab: Compliance information

[![v37](img/propertyDetails/v37.thumb.jpg)](img/propertyDetails/v37.jpg)

Shown when Data: Property has freeholders and a superior landlord; Tab: Property and tenancy details

[![v38](img/propertyDetails/v38.thumb.jpg)](img/propertyDetails/v38.jpg)

Shown when Data: Property has freeholders and a superior landlord; Tab: People responsible for this property

[![v39](img/propertyDetails/v39.thumb.jpg)](img/propertyDetails/v39.jpg)

Shown when Data: Property has freeholders and a superior landlord; Tab: Compliance information


### Team members

`/landlord/team-members`

[![v1](img/teamMembers/v1.thumb.jpg)](img/teamMembers/v1.jpg)

Shown when Data: Organisation admin; Tab: Administrators (3)

[![v2](img/teamMembers/v2.thumb.jpg)](img/teamMembers/v2.jpg)

Shown when Data: Organisation admin; Tab: Editors (1)

[![v3](img/teamMembers/v3.thumb.jpg)](img/teamMembers/v3.jpg)

Shown when Data: Organisation admin; Tab: Invitations (3)


### Are you sure you want to log out?

`/confirm-sign-out`

[![v1](img/confirmSignOut/v1.thumb.jpg)](img/confirmSignOut/v1.jpg)

Shown when Data: Individual landlord with properties


### Page not found

`/landlord/journey-map-page-not-found`

[![v1](img/notFound/v1.thumb.jpg)](img/notFound/v1.jpg)

Shown when Data: Error pages


### You do not have permission to access this page

`/landlord/landlord-details/update-phone-number/phone-number`

[![v1](img/accessDenied/v1.thumb.jpg)](img/accessDenied/v1.jpg)

Shown when Data: Inactive landlord


### Sorry, there is a problem with the service

`/landlord/throw-500`

[![v1](img/serviceProblem/v1.thumb.jpg)](img/serviceProblem/v1.jpg)

Shown when Data: Error pages


### Check your answers error

`/error/cya-error`

[![v1](img/checkAnswersError/v1.thumb.jpg)](img/checkAnswersError/v1.jpg)

Shown when Data: Error pages


### Update conflict

`/error/update-conflict-error`

[![v1](img/updateConflict/v1.thumb.jpg)](img/updateConflict/v1.jpg)

Shown when Data: Error pages


### The file you selected was too large

`/error/file-too-large`

[![v1](img/fileTooLarge/v1.thumb.jpg)](img/fileTooLarge/v1.jpg)

Shown when Data: Error pages


### Register as a landlord

`/landlord/register-as-a-landlord`

_Not reached by the generator._

### Register a property

`/landlord/register-property`

_Not reached by the generator._

### Update the number of bedrooms

`/landlord/property-details/1/update-bedrooms`

_Not reached by the generator._

### Update the correspondence address

`/landlord/property-details/1/update-correspondence-address`

_Not reached by the generator._

### Update the correspondence email address

`/landlord/property-details/1/update-correspondence-email`

_Not reached by the generator._

### Update electrical safety

`/landlord/property-details/1/update-electrical-safety`

_Not reached by the generator._

### Update the energy performance certificate

`/landlord/property-details/1/update-epc`

_Not reached by the generator._

### Update the furnished status

`/landlord/property-details/1/update-furnished-status`

_Not reached by the generator._

### Update gas safety

`/landlord/property-details/1/update-gas-safety`

_Not reached by the generator._

### Update households and tenants

`/landlord/property-details/1/update-households-and-tenants`

_Not reached by the generator._

### Invite a joint landlord

`/landlord/property-details/1/invite-joint-landlord`

_Not reached by the generator._

### Update whether the property is occupied

`/landlord/property-details/1/update-occupancy`

_Not reached by the generator._

### Update the rent frequency and amount

`/landlord/property-details/1/update-rent-frequency-and-amount`

_Not reached by the generator._

### Update whether rent includes bills

`/landlord/property-details/1/update-rent-includes-bills`

_Not reached by the generator._

### Update tenancy details

`/landlord/property-details/1/update-tenancy-details`

_Not reached by the generator._

### Update licensing

`/landlord/property-details/1/update-licensing`

_Not reached by the generator._

### Update a property's freeholders

`/landlord/property-details/1/update-freeholders`

_Not reached by the generator._

### Update a property's ownership

`/landlord/property-details/1/update-ownership`

_Not reached by the generator._

### Update a property's manager

`/landlord/property-details/1/update-property-manager`

_Not reached by the generator._

### Update a property's superior landlords

`/landlord/property-details/1/update-superior-landlords`

_Not reached by the generator._

### Update your name

`/landlord/landlord-details/update-name`

_Not reached by the generator._

### Update your date of birth

`/landlord/landlord-details/update-date-of-birth`

_Not reached by the generator._

### Update your email address

`/landlord/landlord-details/update-email`

_Not reached by the generator._

### Update your phone number

`/landlord/landlord-details/update-phone-number`

_Not reached by the generator._

### Update your address

`/landlord/landlord-details/update-address`

_Not reached by the generator._

### Update the organisation name

`/landlord/landlord-details/update-organisation-name`

_Not reached by the generator._

### Update the organisation address

`/landlord/landlord-details/update-organisation-address`

_Not reached by the generator._

### Update the organisation email address

`/landlord/landlord-details/update-organisation-email`

_Not reached by the generator._

### Update the organisation phone number

`/landlord/landlord-details/update-organisation-phone-number`

_Not reached by the generator._

### Update the organisation type

`/landlord/landlord-details/update-organisation-type`

_Not reached by the generator._

### Update whether the organisation is a registered charity

`/landlord/landlord-details/update-organisation-charity`

_Not reached by the generator._

### Update whether the organisation is registered with Companies House

`/landlord/landlord-details/update-companies-house`

_Not reached by the generator._

### Update the organisation's main contact

`/landlord/landlord-details/update-organisation-main-contact`

_Not reached by the generator._

### Update the lead trustee

`/landlord/landlord-details/update-lead-trustee`

_Not reached by the generator._

### Update the governing body

`/landlord/landlord-details/update-governing-body`

_Not reached by the generator._

### Cancel a joint landlord invitation

`/landlord/cancel-joint-landlord-invitation/3`

_Not reached by the generator._

### Delegate a property to a letting agent

`/landlord/delegate-to-letting-agent/4`

_Not reached by the generator._

### Remove a property's letting agent

`/landlord/property-details/1/remove-letting-agent`

_Not reached by the generator._

### Deactivate a property

`/landlord/deactivate-property/1`

_Not reached by the generator._

### Reactivate a property

`/landlord/reactivate-property/52`

_Not reached by the generator._

### Leave a property you jointly own

`/landlord/leave-property/2`

_Not reached by the generator._

### Invite a team member

`/landlord/team-members/invite`

_Not reached by the generator._

### Change a team member's access level

`/landlord/team-members/3/change-access-level`

_Not reached by the generator._

### Cancel a team member invitation

`/landlord/team-members/cancel-invitation/1`

_Not reached by the generator._
