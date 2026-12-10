package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FormWithSectionHeader.SectionHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.CheckAnswersLandlordRegistrationBasePage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep

class CheckAnswersPageLandlordRegistration(
    page: Page,
) : CheckAnswersLandlordRegistrationBasePage(
        page,
        "${RegisterLandlordController.LANDLORD_REGISTRATION_ROUTE}/${AbstractCheckYourAnswersStep.ROUTE_SEGMENT}",
    ) {
    override val expectedTitleHeading = "Check your landlord registration answers"

    val sectionHeader = SectionHeader(page.locator("main"))

    val summaryList = CheckAnswersLandlordRegistrationSummaryList(page)

    class CheckAnswersLandlordRegistrationSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val landlordTypeRow = getRow("Landlord type")
        val emailRow = getRow("Email address")
        val homeAddressRow = getRow("Home address")
    }
}
