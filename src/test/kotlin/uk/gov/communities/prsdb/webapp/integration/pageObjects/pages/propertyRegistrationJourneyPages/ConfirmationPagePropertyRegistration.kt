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
    val stepsLeftHeading = page.locator("h2:has-text('Steps left for this property')")
    val provideMissingDetailsStep = page.locator("#provide-missing-details-step")
    val lettingAgentStep = page.locator("#letting-agent-step")
    val jointLandlordStep = page.locator("#joint-landlords-step")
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
