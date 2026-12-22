package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_BASE_URL
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL

@WebMvcTest(RootController::class)
class RootControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @Test
    fun `index redirects an unauthenticated user to sign in`() {
        mvc
            .get("/")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("/oauth2/authorization/one-login")
            }
    }

    @Test
    fun `redirectDashboardToRoot redirects an unauthenticated user to the root page`() {
        mvc
            .get("/dashboard")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("/")
            }
    }

    @Test
    @WithMockUser
    fun `redirectDashboardToRoot redirects a signed-in user to the root page`() {
        mvc
            .get("/dashboard")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("/")
            }
    }

    @Test
    @WithMockUser
    fun `index redirects a signed-in user with no landlord account to landlord registration`() {
        whenever(dashboardUrlProvider.getDashboardUrlForCurrentUser()).thenReturn(null)

        mvc
            .get("/")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_REGISTRATION_ROUTE)
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `index redirects a landlord to the landlord dashboard`() {
        whenever(dashboardUrlProvider.getDashboardUrlForCurrentUser()).thenReturn(LANDLORD_DASHBOARD_URL)

        mvc
            .get("/")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_DASHBOARD_URL)
            }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `index redirects a local council user to the local council dashboard`() {
        whenever(dashboardUrlProvider.getDashboardUrlForCurrentUser()).thenReturn(LOCAL_COUNCIL_DASHBOARD_URL)

        mvc
            .get("/")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LOCAL_COUNCIL_DASHBOARD_URL)
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `index redirects a system operator to the system operator dashboard`() {
        whenever(dashboardUrlProvider.getDashboardUrlForCurrentUser()).thenReturn(SYSTEM_OPERATOR_DASHBOARD_URL)

        mvc
            .get("/")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(SYSTEM_OPERATOR_DASHBOARD_URL)
            }
    }

    @Test
    fun `landlordIndex redirects an unauthenticated user to sign in`() {
        mvc
            .get(LANDLORD_BASE_URL)
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("/oauth2/authorization/one-login")
            }
    }

    @Test
    @WithMockUser
    fun `landlordIndex redirects a signed-in user with no landlord account to landlord registration`() {
        whenever(dashboardUrlProvider.getDashboardUrlForCurrentUser()).thenReturn(null)

        mvc
            .get(LANDLORD_BASE_URL)
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_REGISTRATION_ROUTE)
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `landlordIndex redirects a landlord to the landlord dashboard`() {
        whenever(dashboardUrlProvider.getDashboardUrlForCurrentUser()).thenReturn(LANDLORD_DASHBOARD_URL)

        mvc
            .get(LANDLORD_BASE_URL)
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_DASHBOARD_URL)
            }
    }
}
