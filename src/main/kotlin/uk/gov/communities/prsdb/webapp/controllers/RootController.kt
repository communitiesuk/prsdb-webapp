package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.DASHBOARD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.ACTING_AS_LANDLORD_BASE_URL
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_BASE_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.services.DashboardUrlProvider

@PrsdbController
@RequestMapping("/")
class RootController(
    private val dashboardUrlProvider: DashboardUrlProvider,
) {
    @GetMapping
    fun index(authentication: Authentication?): String {
        if (authentication == null || authentication is AnonymousAuthenticationToken) {
            return "redirect:$SIGN_IN_ROUTE"
        }
        return redirectToDashboardOrLandlordRegistration()
    }

    // Deployed environments rewrite "/" on the landlord domain to this route. The landlord security chain handles sign in.
    // This must not redirect to "/", as that would be rewritten back to this route.
    // Returns CharSequence rather than String so that AbsoluteUrlProvider can proxy this method's return type.
    @GetMapping(LANDLORD_BASE_URL, ACTING_AS_LANDLORD_BASE_URL)
    fun landlordIndex(): CharSequence = redirectToDashboardOrLandlordRegistration()

    @GetMapping("/$DASHBOARD_PATH_SEGMENT")
    fun redirectDashboardToRoot(): String = "redirect:/"

    private fun redirectToDashboardOrLandlordRegistration(): String =
        "redirect:${dashboardUrlProvider.getDashboardUrlForCurrentUser() ?: LANDLORD_REGISTRATION_ROUTE}"

    companion object {
        private const val SIGN_IN_ROUTE = "/oauth2/authorization/one-login"
    }
}
