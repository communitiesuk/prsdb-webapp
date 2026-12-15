package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterPropertyController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FormWithSectionHeader.SectionHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.PageWithYesNoRadios
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.ConfirmEpcRetrievedByUprnStep

class ConfirmEpcDetailsRetrievedByUprnFormPagePropertyRegistration(
    page: Page,
) : PageWithYesNoRadios(
        page,
        RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE +
            "/${ConfirmEpcRetrievedByUprnStep.ROUTE_SEGMENT}",
    ) {
    val sectionHeader = SectionHeader(page.locator("main"))
    val summaryList = ConfirmEpcDetailsSummaryList(page)

    class ConfirmEpcDetailsSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val addressRow = getRow("Address")
    }
}
