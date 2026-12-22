package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_FEE_GUIDANCE_URL
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.PaymentSummaryFormPagePropertyRegistration

class PropertyRegistrationPaymentSinglePageTests : IntegrationTestWithMutableData("data-local.sql") {
    @Test
    fun `submitting check your answers routes to the payment summary step`(page: Page) {
        val checkAnswersPage = navigator.goToPropertyRegistrationCheckAnswersPage()
        assertThat(checkAnswersPage.submitButton).containsText("Submit and pay")

        checkAnswersPage.confirm()

        val paymentSummaryPage = assertPageIs(page, PaymentSummaryFormPagePropertyRegistration::class)
        assertThat(paymentSummaryPage.heading).containsText("Property fee")
        assertThat(paymentSummaryPage.form.submitButton).containsText("Go to payment")

        assertThat(paymentSummaryPage.feeGuidanceLink).hasAttribute("href", PROPERTY_FEE_GUIDANCE_URL)
    }
}
