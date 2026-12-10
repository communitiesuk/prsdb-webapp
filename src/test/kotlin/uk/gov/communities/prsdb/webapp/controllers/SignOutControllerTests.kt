package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE
import kotlin.test.Test

@WebMvcTest(SignOutController::class)
class SignOutControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @Test
    fun `confirmSignOut adds the signed-in user's email to the model`() {
        mvc
            .get(CONFIRM_SIGN_OUT_ROUTE) {
                with(oidcLogin().idToken { it.claim("email", "user@example.com") })
            }.andExpect {
                status { isOk() }
                view { name("confirmSignOutPage") }
                model { attribute("email", "user@example.com") }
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
    fun `confirmLocalCouncilSignOut returns the local council sign out page`() {
        mvc
            .get(LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE) {
                with(oidcLogin())
            }.andExpect {
                status { isOk() }
                view { name("localCouncilConfirmSignOutPage") }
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
}
