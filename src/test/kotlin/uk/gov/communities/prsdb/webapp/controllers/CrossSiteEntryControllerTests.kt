package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.post
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController.Companion.CROSS_SITE_ENTRY_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.JourneyIdProvider
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentReturnStep
import uk.gov.communities.prsdb.webapp.services.PaymentReferenceParameterService

@WebMvcTest(CrossSiteEntryController::class)
class CrossSiteEntryControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    private val registrationPaymentReturnPath =
        "${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}"

    // Like Encoded's POST: no user, session or CSRF token, our parameters plus the payment result fields Encoded adds
    private fun MockHttpServletRequestDsl.encodedReturnParameters(journeyId: String = "journey-id") {
        param(JourneyIdProvider.PARAMETER_NAME, journeyId)
        param(PaymentReferenceParameterService.PARAMETER_NAME, "payment-ref")
        param("orderId", "order-id")
        param("transactionId", "transaction-id")
        param("result", "success")
    }

    @Test
    fun `an anonymous POST to the property registration payment return entry redirects to the payment return page`() {
        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath") { encodedReturnParameters() }
            .andExpect {
                status { isSeeOther() }
                header {
                    string(HttpHeaders.LOCATION, "$registrationPaymentReturnPath?journeyId=journey-id&paymentReference=payment-ref")
                }
            }
    }

    @Test
    fun `the payment return entry encodes the parameters it passes on`() {
        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath") { encodedReturnParameters(journeyId = "journey&evil=1") }
            .andExpect {
                header {
                    string(
                        HttpHeaders.LOCATION,
                        "$registrationPaymentReturnPath?journeyId=journey%26evil%3D1&paymentReference=payment-ref",
                    )
                }
            }
    }

    @Test
    fun `an anonymous POST to the property reactivation payment return entry redirects to the payment return page`() {
        val reactivationPaymentReturnPath =
            "${ReactivatePropertyController.getPropertyReactivationBasePath(123L)}/${PaymentReturnStep.ROUTE_SEGMENT}"

        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE$reactivationPaymentReturnPath") { encodedReturnParameters() }
            .andExpect {
                status { isSeeOther() }
                header {
                    string(HttpHeaders.LOCATION, "$reactivationPaymentReturnPath?journeyId=journey-id&paymentReference=payment-ref")
                }
            }
    }

    @Test
    fun `a POST to a cross-site entry route gets the security headers without creating a session`() {
        val result =
            mvc
                .post("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath") { encodedReturnParameters() }
                .andExpect {
                    header {
                        exists("Content-Security-Policy")
                        exists("Permissions-Policy")
                    }
                }
                .andReturn()

        assertNull(result.request.getSession(false))
    }
}
