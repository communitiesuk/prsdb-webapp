package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.RegisterPropertyController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Button
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage
import java.util.regex.Pattern

class ConfirmationPagePropertyRegistration(
    page: Page,
) : BasePage(page, "${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT") {
    val registrationNumberText: String = page.locator("#registration-number").textContent().trim()
    val whatYouNeedToDoNextHeading = page.locator("h2:has-text('What you need to do next')")
    val whatHappensNextHeading = page.locator("h2:has-text('What happens next')")
    val lettingAgentSubHeading =
        page.locator("h3:has-text('Your letting agent or property manager needs to provide the remaining required details')")
    val paymentSummaryHeading = page.locator("h2:has-text('Payment details')")
    val paymentSummaryList = PaymentSummaryList(page)

    val goToDashboardButton = Button.byText(page, "Go to dashboard")
    val registerAnotherPropertyButton = Button.byText(page, "Register another property")

    class PaymentSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val amountRow = getRow(Pattern.compile("^Amount$"))
        val paymentDateRow = getRow("Payment date")
        val renewalDateRow = getRow("Renewal date")
    }
}
