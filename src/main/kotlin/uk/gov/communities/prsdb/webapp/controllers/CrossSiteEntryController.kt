package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.CROSS_SITE_ENTRY_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController.Companion.CROSS_SITE_ENTRY_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentReturnStep

/**
 * Entry points for POSTs from other sites, such as Encoded returning a system operator after a MOTO payment.
 *
 * Browsers don't send our SameSite=Lax session cookie with these POSTs, so they mustn't use the session: a new session's
 * cookie would replace the user's. Each endpoint redirects to its own path without the cross-site entry prefix, which the
 * browser requests with a GET and the session cookie. That page applies the usual access rules, feature flags and
 * validation, and does the work.
 *
 * Any other POST is redirected home. The endpoints mustn't fail, as RedirectOnlyFilter replaces any response that isn't a
 * redirect with a bodiless error, so they don't read any parameters and aren't feature flagged (flag overrides are stored
 * in the session).
 */
@PrsdbController
@RequestMapping(CROSS_SITE_ENTRY_ROUTE)
class CrossSiteEntryController {
    @PostMapping(
        "${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}",
        "${ReactivatePropertyController.PROPERTY_REACTIVATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}",
    )
    fun redirectToDestination(request: HttpServletRequest): ResponseEntity<Unit> {
        val queryString = request.queryString?.let { "?$it" } ?: ""
        val destination = request.requestURI.removePrefix(CROSS_SITE_ENTRY_ROUTE) + queryString
        return ResponseEntity.status(HttpStatus.SEE_OTHER).header(HttpHeaders.LOCATION, destination).build()
    }

    @PostMapping("/**")
    fun redirectToHome(): ResponseEntity<Unit> = ResponseEntity.status(HttpStatus.SEE_OTHER).header(HttpHeaders.LOCATION, "/").build()

    companion object {
        const val CROSS_SITE_ENTRY_ROUTE = "/$CROSS_SITE_ENTRY_PATH_SEGMENT"
    }
}
