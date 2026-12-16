package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.GeneratePassphraseController.Companion.GENERATE_PASSPHRASE_URL
import uk.gov.communities.prsdb.webapp.controllers.ManageLocalCouncilAdminsController.Companion.INVITE_LOCAL_COUNCIL_ADMIN_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.MetricsController.Companion.METRICS_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController.Companion.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController.Companion.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import kotlin.test.Test

@WebMvcTest(SystemOperatorDashboardController::class)
@Import(MessageSourceConfig::class)
class SystemOperatorDashboardControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @Test
    fun `index returns a redirect for unauthenticated user`() {
        mvc.get("/$SYSTEM_OPERATOR_PATH_SEGMENT").andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser
    fun `index returns 403 for unauthorized user`() {
        mvc.get("/$SYSTEM_OPERATOR_PATH_SEGMENT").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `index returns a redirect for authorised system operator`() {
        mvc.get("/$SYSTEM_OPERATOR_PATH_SEGMENT").andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    fun `systemOperatorDashboard returns a redirect for unauthenticated user`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser
    fun `systemOperatorDashboard returns 403 for unauthorized user`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `systemOperatorDashboard returns 403 for a landlord`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `systemOperatorDashboard returns 403 for a local council user`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_ADMIN"])
    fun `systemOperatorDashboard returns 403 for a local council admin`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `systemOperatorDashboard returns 200 and the dashboard view for a system operator`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isOk() }
            view { name("systemOperatorDashboard") }
            model {
                attribute("generatePassphraseUrl", GENERATE_PASSPHRASE_URL)
                attribute("inviteLocalCouncilAdminUrl", INVITE_LOCAL_COUNCIL_ADMIN_ROUTE)
                attribute("metricsUrl", METRICS_URL)
            }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `systemOperatorDashboard renders a link to generate a passphrase`() {
        mvc
            .get(SYSTEM_OPERATOR_DASHBOARD_URL)
            .andExpect {
                status { isOk() }
                content {
                    string(containsString("Generate a passphrase"))
                    string(containsString(GENERATE_PASSPHRASE_URL))
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `systemOperatorDashboard includes the search and register landlord urls`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isOk() }
            model {
                attribute("searchPropertyUrl", SYSTEM_OPERATOR_SEARCH_PROPERTY_URL)
                attribute("searchLandlordUrl", SYSTEM_OPERATOR_SEARCH_LANDLORD_URL)
                attribute("registerLandlordUrl", ASSISTED_LANDLORD_REGISTRATION_ROUTE)
            }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `systemOperatorDashboard renders the search section`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isOk() }
            content {
                string(containsString("Search and view a landlord or property record"))
                string(containsString("Search for a property"))
                string(containsString(SYSTEM_OPERATOR_SEARCH_PROPERTY_URL))
                string(containsString("Search for a landlord"))
                string(containsString(SYSTEM_OPERATOR_SEARCH_LANDLORD_URL))
            }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `systemOperatorDashboard renders the register a landlord button`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            status { isOk() }
            model { attributeExists("registerLandlordUrl") }
            content { string(containsString("Register a landlord")) }
        }
    }

    // TODO PDJB-1709: Assert the button is rendered for admins once the manage system operators page exists
    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR", "SYSTEM_OPERATOR_ADMIN"])
    fun `systemOperatorDashboard does not render the manage system operators button for an admin until the page exists`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            content { string(containsString("/system-operator/system-health")) }
            status { isOk() }
            model { attributeDoesNotExist("manageSystemOperatorsUrl") }
            content { string(not(containsString("Manage system operators"))) }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `systemOperatorDashboard does not render the manage system operators button for a non-admin system operator`() {
        mvc.get(SYSTEM_OPERATOR_DASHBOARD_URL).andExpect {
            content { string(not(containsString("/system-operator/system-health"))) }
            status { isOk() }
            model { attributeDoesNotExist("manageSystemOperatorsUrl") }
            content { string(not(containsString("Manage system operators"))) }
        }
    }
}
