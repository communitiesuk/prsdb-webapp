package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.InviteLocalCouncilAdminPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.MetricsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorSearchLandlordRegisterPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorSearchPropertyRegisterPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.PrivacyNoticePageAssistedLandlordRegistration
import kotlin.test.Test

class SystemOperatorDashboardTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the dashboard loads displaying the system operator heading`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()
        assertThat(dashboard.bannerHeading).containsText("System operator dashboard")
    }

    @Test
    fun `the invite a local council admin button links to the invite page`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()
        dashboard.inviteLocalCouncilAdminButton.clickAndWait()
        assertPageIs(page, InviteLocalCouncilAdminPage::class)
    }

    @Test
    fun `the view metrics button links to the metrics page`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()
        dashboard.metricsButton.clickAndWait()
        assertPageIs(page, MetricsPage::class)
    }

    @Test
    fun `the search for a property button links to the system operator property search page`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()
        dashboard.searchForPropertyButton.clickAndWait()
        assertPageIs(page, SystemOperatorSearchPropertyRegisterPage::class)
    }

    @Test
    fun `the search for a landlord button links to the system operator landlord search page`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()
        dashboard.searchForLandlordButton.clickAndWait()
        assertPageIs(page, SystemOperatorSearchLandlordRegisterPage::class)
    }

    @Test
    fun `the register a landlord button links to the system operator register landlord page`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()
        dashboard.registerLandlordButton.clickAndWait()
        assertPageIs(page, PrivacyNoticePageAssistedLandlordRegistration::class)
    }
}
