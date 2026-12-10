package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.CONFIRM_SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.GOV_UK_HOMEPAGE_URL
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOGOUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import java.security.Principal

@PrsdbController
class SignOutController {
    @GetMapping(CONFIRM_SIGN_OUT_ROUTE)
    fun confirmSignOut(
        model: Model,
        principal: Principal,
    ): String = confirmSignOutPage(model, principal, "signOut.confirm.oneLogin")

    @GetMapping(LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE)
    fun confirmLocalCouncilSignOut(
        model: Model,
        principal: Principal,
    ): String = confirmSignOutPage(model, principal, "signOut.confirm.localCouncil")

    @GetMapping("/$SIGN_OUT_PATH_SEGMENT")
    fun signOut(model: Model): String = signedOutPage(model, signInUrl = "/")

    @GetMapping(LOCAL_COUNCIL_SIGN_OUT_ROUTE)
    fun localCouncilSignOut(model: Model): String = signedOutPage(model, signInUrl = LOCAL_COUNCIL_DASHBOARD_URL)

    private fun signedOutPage(
        model: Model,
        signInUrl: String,
    ): String {
        model.addAttribute("govUkHomepageUrl", GOV_UK_HOMEPAGE_URL)
        model.addAttribute("signInUrl", signInUrl)
        return "signoutPage"
    }

    private fun confirmSignOutPage(
        model: Model,
        principal: Principal,
        contentKey: String,
    ): String {
        model.addAttribute("contentKey", contentKey)
        model.addAttribute("email", ((principal as? OAuth2AuthenticationToken)?.principal as? OidcUser)?.email)
        model.addAttribute("logoutUrl", "/$LOGOUT_PATH_SEGMENT")
        return "confirmSignOutPage"
    }

    companion object {
        const val CONFIRM_SIGN_OUT_ROUTE = "/$CONFIRM_SIGN_OUT_PATH_SEGMENT"
        const val LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE = "/$LOCAL_COUNCIL_PATH_SEGMENT/$CONFIRM_SIGN_OUT_PATH_SEGMENT"
        const val LOCAL_COUNCIL_SIGN_OUT_ROUTE = "/$LOCAL_COUNCIL_PATH_SEGMENT/$SIGN_OUT_PATH_SEGMENT"
    }
}
