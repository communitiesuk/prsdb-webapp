package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryCard
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList

abstract class OrgLandlordDetailsBasePage(
    page: Page,
    urlSegment: String,
) : LandlordDetailsBasePage(page, urlSegment) {
    override val tabs = OrgLandlordDetailsTabs(page)
    val deleteOrganisationLink = Link.byText(page, "Delete organisation")
    val organisationDetailsPanel: Locator = page.locator("#organisation-details")
    val organisationContactsPanel: Locator = page.locator("#organisation-contacts")
    val mainContent: Locator = page.locator("main")
    val mainContactCard = MainContactSummaryCard(page)
    val leadTrusteeCard = LeadTrusteeSummaryCard(page)
    val registrationContactCard = RegistrationContactSummaryCard(page)
    val governingBodyMembersLink = Link.byText(page, "Add, change or remove members of your governing body")
    val organisationDetailsSummaryList = OrganisationDetailsSummaryList(page)

    fun governingBodyMemberCard(memberName: String) = GoverningBodyMemberSummaryCard(page, memberName)

    fun governingBodyMemberCardCount(): Int =
        page
            .locator("#organisation-contacts .govuk-summary-card")
            .filter(Locator.FilterOptions().setHas(page.locator(".govuk-summary-list__key", Page.LocatorOptions().setHasText("Role"))))
            .count()

    class MainContactSummaryCard(
        page: Page,
    ) : SummaryCard(cardAfterHeading(page, "Main contact")) {
        override val summaryList = MainContactSummaryList(locator)

        class MainContactSummaryList(
            parentLocator: Locator,
        ) : SummaryList(parentLocator) {
            val emailRow = getRow("Email")
            val phoneNumberRow = getRow("Phone number")
        }
    }

    class LeadTrusteeSummaryCard(
        page: Page,
    ) : SummaryCard(cardAfterHeading(page, "Lead trustee")) {
        override val summaryList = LeadTrusteeSummaryList(locator)

        class LeadTrusteeSummaryList(
            parentLocator: Locator,
        ) : SummaryList(parentLocator) {
            val dateOfBirthRow = getRow("Date of birth")
            val emailRow = getRow("Email")
            val phoneNumberRow = getRow("Phone number")
            val addressRow = getRow("Address")
        }
    }

    class RegistrationContactSummaryCard(
        page: Page,
    ) : SummaryCard(cardAfterHeading(page, "Registration contact")) {
        override val summaryList = RegistrationContactSummaryList(locator)

        class RegistrationContactSummaryList(
            parentLocator: Locator,
        ) : SummaryList(parentLocator) {
            val dateOfBirthRow = getRow("Date of birth")
            val emailRow = getRow("Email")
            val phoneNumberRow = getRow("Phone number")
        }
    }

    class GoverningBodyMemberSummaryCard(
        page: Page,
        memberName: String,
    ) : SummaryCard(page, memberName) {
        override val summaryList = GoverningBodyMemberSummaryList(locator)

        class GoverningBodyMemberSummaryList(
            parentLocator: Locator,
        ) : SummaryList(parentLocator) {
            val roleRow = getRow("Role")
            val dateOfBirthRow = getRow("Date of birth")
            val addressRow = getRow("Address")
        }
    }

    class OrgLandlordDetailsTabs(
        page: Page,
    ) : LandlordDetailsTabs(page) {
        fun goToOrganisationDetails() = goToTab("Organisation details")

        fun goToOrganisationContacts() = goToTab("Organisation contacts")
    }

    class OrganisationDetailsSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val lrnRow = getRow("Landlord number")
        val registrationDateRow = getRow("Registration date")
        val landlordTypeRow = getRow("Landlord type")
        val nameRow = getRow("Organisation name")
        val addressRow = getRow("Organisation address")
        val emailRow = getRow("Organisation email")
        val phoneRow = getRow("Organisation phone number")
        val organisationTypeRow = getRow("Organisation type")
        val registeredCharityRow = getRow("Registered charity")
        val charityCommissionRow = getRow("Charity commission")
        val charityNumberRow = getRow("Charity number")
        val registeredWithCompaniesHouseRow = getRow("Registered with Companies House")
        val companyNumberRow = getRow("Companies House number")
    }

    companion object {
        private fun cardAfterHeading(
            page: Page,
            heading: String,
        ): Locator = page.locator("#organisation-contacts h3:text-is('$heading') + .govuk-summary-card")
    }
}
