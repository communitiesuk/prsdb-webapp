package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.post
import uk.gov.communities.prsdb.webapp.config.featureFlags.FeatureFlagTestCallingEndpoints
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController.Companion.CROSS_SITE_ENTRY_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.JourneyIdProvider
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentReturnStep
import uk.gov.communities.prsdb.webapp.services.PaymentReferenceParameterService

// TODO PDJB-2288: Delete this class when the ACT_AS_LANDLORD flag is removed
class CrossSiteEntryControllerFeatureFlagTests : FeatureFlagTestCallingEndpoints() {
    private val entryPaths =
        listOf(
            "$CROSS_SITE_ENTRY_ROUTE${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}",
            "$CROSS_SITE_ENTRY_ROUTE${ReactivatePropertyController.getPropertyReactivationBasePath(1L)}/${PaymentReturnStep.ROUTE_SEGMENT}",
        )

    @Test
    fun `cross-site entry routes are unavailable if the act as landlord feature flag is disabled`() {
        featureFlagManager.disableFeature(ACT_AS_LANDLORD)

        entryPaths.forEach { path ->
            mvc
                .post(path) { paymentReturnParameters() }
                .andExpect { status { isNotFound() } }
        }
    }

    @Test
    fun `cross-site entry routes are available if the act as landlord feature flag is enabled`() {
        featureFlagManager.enableFeature(ACT_AS_LANDLORD)

        entryPaths.forEach { path ->
            mvc
                .post(path) { paymentReturnParameters() }
                .andExpect { status { isSeeOther() } }
        }
    }

    private fun MockHttpServletRequestDsl.paymentReturnParameters() {
        param(JourneyIdProvider.PARAMETER_NAME, "journey-id")
        param(PaymentReferenceParameterService.PARAMETER_NAME, "payment-ref")
    }
}
