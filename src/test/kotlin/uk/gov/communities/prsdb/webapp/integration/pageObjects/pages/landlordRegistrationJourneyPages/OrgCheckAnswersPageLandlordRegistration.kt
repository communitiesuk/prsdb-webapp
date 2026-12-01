package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FormWithSectionHeader.SectionHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.PostForm
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryCard
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep

class OrgCheckAnswersPageLandlordRegistration(
    page: Page,
) : BasePage(
        page,
        "${RegisterLandlordController.LANDLORD_REGISTRATION_ROUTE}/${AbstractCheckYourAnswersStep.ROUTE_SEGMENT}",
    ) {
    override val expectedTitleHeading = "Check your organisation registration answers"

    fun confirmAndSubmit() = form.submit()

    val form = PostForm(page)

    val sectionHeader = SectionHeader(page.locator("main"))

    val yourDetails = YourDetailsSummaryList(page)

    val leadTrusteeCard = SummaryCard(page.locator("h3:text-is('Lead trustee') + .govuk-summary-card"), "h4")

    val governingBodyMemberCard =
        SummaryCard(page.locator("h3:text-is('Directors, trustees, partners and other members') + .govuk-summary-card"), "h4")

    val mainContactCard = SummaryCard(page.locator("h2:text-is('Main contact') + .govuk-summary-card"), "h3")

    val landlordDetails = LandlordDetailsSummaryList(page)

    class YourDetailsSummaryList(
        page: Page,
    ) : SummaryList(page, index = 0) {
        val emailRow = getRow("Email")
        val phoneNumberRow = getRow("Phone number")
    }

    class LandlordDetailsSummaryList(
        page: Page,
    ) : SummaryList(page, index = 1) {
        val landlordTypeRow = getRow("Landlord type")
        val organisationNameRow = getRow("Organisation name")
        val organisationAddressRow = getRow("Organisation address")
        val organisationEmailRow = getRow("Organisation email")
        val organisationPhoneRow = getRow("Organisation phone number")
        val organisationTypeRow = getRow("Organisation type")
        val registeredCharityRow = getRow("Registered charity")
        val charityCommissionRow = getRow("Charity commission")
        val charityNumberRow = getRow("Charity number")
        val registeredWithCompaniesHouseRow = getRow("Registered with Companies House")
        val companiesHouseNumberRow = getRow("Companies House number")
    }
}
