package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.communities.prsdb.webapp.services.LocalCouncilInvitationService
import uk.gov.communities.prsdb.webapp.services.LocalCouncilService

class SignInProviderSeparationTests : IntegrationTestWithMutableData("data-mockuser-not-local-council-user.sql") {
    @Autowired
    lateinit var localCouncilService: LocalCouncilService

    @Autowired
    lateinit var invitationService: LocalCouncilInvitationService

    @Test
    fun `a user signed in through One Login is sent to Internal Access when opening a local council invitation`(page: Page) {
        page.waitForRequest({ it.url().contains(ONE_LOGIN_AUTHORIZE_PATH) }, quickTimeout) {
            navigator.navigateToLandlordDashboard()
        }
        val token =
            invitationService.createInvitationToken(
                email = "anyEmail@test.com",
                council = localCouncilService.retrieveLocalCouncilById(2),
            )

        page.waitForRequest({ it.url().contains(INTERNAL_ACCESS_AUTHORIZE_PATH) }, quickTimeout) {
            navigator.navigateToLocalCouncilUserRegistrationAcceptInvitationRoute(token)
        }
    }

    // waitForRequest throws if no matching request is made before the timeout
    private val quickTimeout = Page.WaitForRequestOptions().setTimeout(5000.0)

    companion object {
        private const val ONE_LOGIN_AUTHORIZE_PATH = "/local/one-login/authorize"
        private const val INTERNAL_ACCESS_AUTHORIZE_PATH = "/local/internal-access/authorize"
    }
}
