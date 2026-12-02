package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AvailableWhenFeatureEnabled
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.CROSS_SITE_ENTRY_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController.Companion.CROSS_SITE_ENTRY_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.JourneyIdProvider
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentReturnStep
import uk.gov.communities.prsdb.webapp.services.PaymentReferenceParameterService

/**
 * Entry points for POSTs from other sites, such as Encoded returning a system operator after a MOTO payment.
 *
 * Browsers don't send our SameSite=Lax session cookie with these POSTs, so they mustn't use the session: a new session's
 * cookie would replace the user's. Nothing in the POST is trusted. Each endpoint redirects to the matching GET, which the
 * browser makes with the session cookie, and that page does the work. See CrossSiteEntrySecurityConfig.
 *
 * The endpoints are deliberately public, as the requests have no session to authenticate. The GET each one redirects to
 * applies the usual access rules.
 */
@PrsdbController
@RequestMapping(CROSS_SITE_ENTRY_ROUTE)
class CrossSiteEntryController {
    // TODO PDJB-2288: Remove this annotation when the ACT_AS_LANDLORD flag is removed
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    @PostMapping("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}")
    fun propertyRegistrationPaymentReturn(
        @RequestParam(JourneyIdProvider.PARAMETER_NAME) journeyId: String,
        @RequestParam(PaymentReferenceParameterService.PARAMETER_NAME) paymentReference: String,
    ): ResponseEntity<Unit> =
        redirectToPaymentReturn(
            "${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}",
            journeyId,
            paymentReference,
        )

    // TODO PDJB-2288: Remove this annotation when the ACT_AS_LANDLORD flag is removed
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    @PostMapping("${ReactivatePropertyController.PROPERTY_REACTIVATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}")
    fun propertyReactivationPaymentReturn(
        @PathVariable propertyOwnershipId: Long,
        @RequestParam(JourneyIdProvider.PARAMETER_NAME) journeyId: String,
        @RequestParam(PaymentReferenceParameterService.PARAMETER_NAME) paymentReference: String,
    ): ResponseEntity<Unit> =
        redirectToPaymentReturn(
            "${ReactivatePropertyController.getPropertyReactivationBasePath(propertyOwnershipId)}/${PaymentReturnStep.ROUTE_SEGMENT}",
            journeyId,
            paymentReference,
        )

    private fun redirectToPaymentReturn(
        path: String,
        journeyId: String,
        paymentReference: String,
    ): ResponseEntity<Unit> {
        // Encoding after building treats the values literally, rather than as URI template variables
        val location =
            UriComponentsBuilder
                .fromPath(path)
                .queryParam(JourneyIdProvider.PARAMETER_NAME, journeyId)
                .queryParam(PaymentReferenceParameterService.PARAMETER_NAME, paymentReference)
                .build()
                .encode()
                .toUri()
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(location).build()
    }

    companion object {
        const val CROSS_SITE_ENTRY_ROUTE = "/$CROSS_SITE_ENTRY_PATH_SEGMENT"
    }
}
