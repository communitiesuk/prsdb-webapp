package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.CheckAnswersLandlordRegistrationBasePage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep

class AssistedCheckAnswersPageLandlordRegistration(
    page: Page,
) : CheckAnswersLandlordRegistrationBasePage(
        page,
        "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${AbstractCheckYourAnswersStep.ROUTE_SEGMENT}",
    ) {
    val summaryList = AssistedCheckAnswersLandlordRegistrationSummaryList(page)

    class AssistedCheckAnswersLandlordRegistrationSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val nameRow = getRow("Name")
        val emailRow = getRow("Email address")
        val landlordTypeRow = getRow("Landlord type")
    }
}
