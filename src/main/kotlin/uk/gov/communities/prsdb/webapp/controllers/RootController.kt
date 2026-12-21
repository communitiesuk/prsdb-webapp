package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.DASHBOARD_PATH_SEGMENT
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
        return "redirect:${dashboardUrlProvider.getDashboardUrlForCurrentUser() ?: LANDLORD_REGISTRATION_ROUTE}"
    }

    @GetMapping("/$DASHBOARD_PATH_SEGMENT")
    fun redirectDashboardToRoot(): String = "redirect:/"

    companion object {
        private const val SIGN_IN_ROUTE = "/oauth2/authorization/one-login"
    }
}
