package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.OUTSTANDING_ACTIONS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ActingAsLandlordDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.OutstandingActionsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import kotlin.test.assertContains
import kotlin.test.assertFalse

class ActingAsLandlordTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `clicking act as this landlord shows that landlord's dashboard in the acting area`(page: Page) {
        val dashboard = startActingAsLandlord(page)

        assertThat(dashboard.dashboardBannerHeading).containsText(ACTED_AS_LANDLORD_NAME)
    }

    @Test
    fun `following a landlord link while acting stays in the acting area`(page: Page) {
        val dashboard = startActingAsLandlord(page)

        dashboard.outstandingActionsButton.clickAndWait()

        assertPageIs(page, OutstandingActionsPage::class)
        // TODO PDJB-1912: Assert the acting as a landlord banner is shown instead of checking the URL
        assertContains(page.url(), "/$SYSTEM_OPERATOR_PATH_SEGMENT/$LANDLORD_PATH_SEGMENT/$OUTSTANDING_ACTIONS_PATH_SEGMENT")
    }

    @Test
    fun `signing in again stops acting as the landlord`(page: Page) {
        startActingAsLandlord(page)

        navigator.navigate("/oauth2/authorization/one-login")
        val dashboard = navigator.goToLandlordDashboard()

        // TODO PDJB-1912: Assert the acting as a landlord banner is not shown instead of checking the URL
        assertFalse(page.url().contains("/$SYSTEM_OPERATOR_PATH_SEGMENT/"), "Expected to have stopped acting, but was ${page.url()}")
        assertThat(dashboard.dashboardBannerHeading).containsText(SIGNED_IN_LANDLORD_NAME)
    }

    private fun startActingAsLandlord(page: Page): ActingAsLandlordDashboardPage {
        navigator.goToLandlordDetailsAsASystemOperator(ACTED_AS_LANDLORD_ID).actAsLandlordButton.clickAndWait()
        return assertPageIs(page, ActingAsLandlordDashboardPage::class)
    }

    companion object {
        private const val ACTED_AS_LANDLORD_ID = 2L
        private const val ACTED_AS_LANDLORD_NAME = "Alexandra Davies"
        private const val SIGNED_IN_LANDLORD_NAME = "Alexander Smith"
    }
}
