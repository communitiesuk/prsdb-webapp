package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.CheckAnswersLandlordRegistrationBasePage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep

class CheckAnswersPageAssistedLandlordRegistration(
    page: Page,
) : CheckAnswersLandlordRegistrationBasePage(
        page,
        "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${AbstractCheckYourAnswersStep.ROUTE_SEGMENT}",
    ) {
    override val expectedTitleHeading = "Check your landlord registration answers"

    val summaryList = AssistedCheckAnswersLandlordRegistrationSummaryList(page)

    class AssistedCheckAnswersLandlordRegistrationSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val nameRow = getRow("Name")
        val emailRow = getRow("Email address")
        val landlordTypeRow = getRow("Landlord type")
        val homeAddressRow = getRow("Home address")
    }
}
