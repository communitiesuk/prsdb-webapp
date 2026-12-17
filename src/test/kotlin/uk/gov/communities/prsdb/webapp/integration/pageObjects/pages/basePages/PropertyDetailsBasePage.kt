package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BackLink
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Tabs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.TicketPanel

abstract class PropertyDetailsBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val tabs = PropertyDetailsTabs(page)
    val propertyComplianceSummaryList = PropertyComplianceSummaryList(page)
    val gasSafetyCard = GasSafetySummaryCard(page, "Gas safety certificate")
    val electricalSafetyCard = ElectricalSafetySummaryCard(page, "Electrical safety certificate")
    val epcCard = EpcSummaryCard(page, "Energy performance certificate (EPC)")
    val landlordSummaryList = LandlordSummaryList(page)

    val backLink = BackLink.default(page)

    val heading = Heading(page.locator("main h1"))

    val lettingAgentPanel = TicketPanel(page)

    val propertyDetailsSummaryList = PropertyDetailsSummaryList(page)

    val contactDetailsSummaryList = ContactDetailsSummaryList(page)

    val landlordsHeading = Heading(page.locator("#landlords-heading"))

    fun sectionHeading(text: String) =
        page.locator(
            "#property-details h3.govuk-heading-s",
            Page.LocatorOptions().setHasText(text),
        )

    fun peopleAndContactsSectionHeading(text: String) =
        page.locator(
            "#people-responsible h3.govuk-heading-s",
            Page.LocatorOptions().setHasText(text),
        )

    fun bodyParagraph(text: String) =
        page.locator(
            "#property-details p.govuk-body",
            Page.LocatorOptions().setHasText(text),
        )

    class PropertyDetailsTabs(
        page: Page,
    ) : Tabs(page) {
        fun goToPeopleResponsible() {
            goToTab("People and contacts")
        }

        fun goToPropertyDetails() {
            goToTab("Property and tenancy")
        }

        fun goToComplianceInformation() {
            goToTab("Compliance certificates")
        }
    }

    class PropertyDetailsSummaryList(
        page: Page,
    ) : SummaryList(page.locator("#property-details")) {
        val actionLinks: Locator = locator.locator(".govuk-summary-list__actions .govuk-link")

        val addressRow = getRow("Address")
        val propertyTypeRow = getRow("Property type")
        val occupancyRow = getRow("Is this property occupied by tenants?")
        val licensingRow = getRow("Licensing")
        val licensingTypeRow = getRow("Licence type")
        val licensingNumberRow = getRow("Licence number")
        val tenancyRow = getRow("Tenancy")
        val numberOfHouseholdsRow = getRow("Number of households")
        val numberOfPeopleRow = getRow("Number of people")
        val numberOfBedroomsRow = getRow("Number of bedrooms")
        val rentIncludesBillsRow = getRow("Does the rent include bills?")
        val billsIncludedRow = getRow("Bills included")
        val furnishedStatusRow = getRow("Furnishing type")
        val rentFrequencyRow = getRow("Rent frequency")
        val rentAmountRow = getRow("Rent amount")
        val systemOperatorNotesRow = getRow("System operator notes")
    }

    class ContactDetailsSummaryList(
        page: Page,
    ) : SummaryList(page.locator("#people-responsible")) {
        val contactEmailAddressRow = getRow("Contact email address")
        val contactPostalAddressRow = getRow("Contact postal address")
    }

    class PropertyComplianceSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val gasSafetyRow = getRow("Gas safety certificate")
        val electricalSafetyRow = getRow("Electrical safety certificate")
        val eicrRow = getRow("Electrical Installation Condition Report (EICR)")
        val eicRow = getRow("Electrical Installation Certificate (EIC)")
        val epcRow = getRow("Energy Performance Certificate (EPC)")
        val meesExemptionRow = getRow("MEES exemption")
        val fireSafetyRow = getRow("Fire safety responsibilities")
        val propertySafetyRow = getRow("Health and safety in rental properties")
        val responsibilityToTenantsRow = getRow("Your responsibilities to your tenants")
    }
}
