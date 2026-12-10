package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_SIGN_OUT_ROUTE
import kotlin.test.Test

@WebMvcTest(SignOutController::class)
class SignOutControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @Test
    fun `confirmSignOut adds the signed-in user's email and the One Login content to the model`() {
        mvc
            .get(CONFIRM_SIGN_OUT_ROUTE) {
                with(oidcLogin().idToken { it.claim("email", "user@example.com") })
            }.andExpect {
                status { isOk() }
                view { name("confirmSignOutPage") }
                model { attribute("email", "user@example.com") }
                model { attribute("contentKey", "signOut.confirm.oneLogin") }
            }
    }

    @Test
    fun `confirmSignOut adds no email to the model when the signed-in user has none`() {
        mvc
            .get(CONFIRM_SIGN_OUT_ROUTE) {
                with(oidcLogin())
            }.andExpect {
                status { isOk() }
                model { attributeDoesNotExist("email") }
            }
    }

    @Test
    fun `confirmSignOut redirects unauthenticated users to sign in`() {
        mvc
            .get(CONFIRM_SIGN_OUT_ROUTE)
            .andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    fun `confirmLocalCouncilSignOut adds the signed-in user's email and the local council content to the model`() {
        mvc
            .get(LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE) {
                with(oidcLogin().idToken { it.claim("email", "user@example.com") })
            }.andExpect {
                status { isOk() }
                view { name("confirmSignOutPage") }
                model { attribute("email", "user@example.com") }
                model { attribute("contentKey", "signOut.confirm.localCouncil") }
            }
    }

    @Test
    fun `confirmLocalCouncilSignOut adds no email to the model when the signed-in user has none`() {
        mvc
            .get(LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE) {
                with(oidcLogin())
            }.andExpect {
                status { isOk() }
                model { attributeDoesNotExist("email") }
            }
    }

    @Test
    fun `confirmLocalCouncilSignOut redirects unauthenticated users to sign in`() {
        mvc
            .get(LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE)
            .andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    fun `signOut shows signed out users a sign in link to the landlord service`() {
        mvc
            .get("/$SIGN_OUT_PATH_SEGMENT")
            .andExpect {
                status { isOk() }
                view { name("signoutPage") }
                model { attribute("signInUrl", "/") }
            }
    }

    @Test
    fun `localCouncilSignOut shows signed out users a sign in link to the local council dashboard`() {
        mvc
            .get(LOCAL_COUNCIL_SIGN_OUT_ROUTE)
            .andExpect {
                status { isOk() }
                view { name("signoutPage") }
                model { attribute("signInUrl", LOCAL_COUNCIL_DASHBOARD_URL) }
            }
    }
}
