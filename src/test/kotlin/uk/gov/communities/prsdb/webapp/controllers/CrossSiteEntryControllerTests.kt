package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.get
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

    private val returnQueryString =
        "?${JourneyIdProvider.PARAMETER_NAME}=journey-id&${PaymentReferenceParameterService.PARAMETER_NAME}=payment-ref"

    // Like Encoded's POST: no user, session or CSRF token, with the payment result fields Encoded adds in the body
    private fun MockHttpServletRequestDsl.encodedReturnFields() {
        param("orderId", "order-id")
        param("transactionId", "transaction-id")
        param("result", "success")
    }

    @Test
    fun `an anonymous POST to the property registration payment return entry redirects to the payment return page`() {
        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath$returnQueryString") { encodedReturnFields() }
            .andExpect {
                status { isSeeOther() }
                header { string(HttpHeaders.LOCATION, "$registrationPaymentReturnPath$returnQueryString") }
            }
    }

    @Test
    fun `an anonymous POST to the property reactivation payment return entry redirects to the payment return page`() {
        val reactivationPaymentReturnPath =
            "${ReactivatePropertyController.getPropertyReactivationBasePath(123L)}/${PaymentReturnStep.ROUTE_SEGMENT}"

        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE$reactivationPaymentReturnPath$returnQueryString") { encodedReturnFields() }
            .andExpect {
                status { isSeeOther() }
                header { string(HttpHeaders.LOCATION, "$reactivationPaymentReturnPath$returnQueryString") }
            }
    }

    @Test
    fun `a POST to a payment return entry without a query string still redirects to the payment return page`() {
        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath")
            .andExpect {
                status { isSeeOther() }
                header { string(HttpHeaders.LOCATION, registrationPaymentReturnPath) }
            }
    }

    @Test
    fun `a POST to a cross-site entry route gets the security headers without creating a session`() {
        val result =
            mvc
                .post("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath$returnQueryString") { encodedReturnFields() }
                .andExpect {
                    header {
                        exists("Content-Security-Policy")
                        exists("Permissions-Policy")
                    }
                }.andReturn()

        assertNull(result.request.getSession(false))
    }

    @Test
    fun `a GET to a cross-site entry route is forbidden with the security headers`() {
        mvc
            .get("$CROSS_SITE_ENTRY_ROUTE$registrationPaymentReturnPath$returnQueryString")
            .andExpect {
                status { isForbidden() }
                header {
                    exists("Content-Security-Policy")
                    exists("Permissions-Policy")
                }
            }
    }

    @Test
    fun `a POST to an unknown cross-site entry route redirects to the home page`() {
        mvc
            .post("$CROSS_SITE_ENTRY_ROUTE/unknown-path") { encodedReturnFields() }
            .andExpect {
                status { isSeeOther() }
                header { string(HttpHeaders.LOCATION, "/") }
            }
    }
}
