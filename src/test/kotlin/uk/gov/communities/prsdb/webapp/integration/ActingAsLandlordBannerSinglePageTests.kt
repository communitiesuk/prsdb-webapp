package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import kotlin.test.Test

class ActingAsLandlordBannerSinglePageTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the banner is not shown when the system operator is not acting as a landlord`(page: Page) {
        val dashboard = navigator.goToSystemOperatorDashboard()

        assertThat(dashboard.actingAsLandlordBanner).hasCount(0)
    }

    @Test
    fun `the banner shows the individual landlord being acted as`(page: Page) {
        val dashboard = navigator.goLandlordDashboardActingAsLandlord(INDIVIDUAL_LANDLORD_ID)

        assertThat(dashboard.actingAsLandlordBanner).containsText("Acting as")
        assertThat(dashboard.actingAsLandlordBanner).containsText("Alexandra Davies $INDIVIDUAL_LANDLORD_REGISTRATION_NUMBER.")
    }

    @Test
    fun `the banner shows the organisation member being acted as`(page: Page) {
        val dashboard = navigator.goLandlordDashboardActingAsLandlord(ORGANISATIONAL_LANDLORD_ID, ORGANISATIONAL_LANDLORD_MEMBER_ID)

        assertThat(dashboard.actingAsLandlordBanner)
            .containsText("Beth Admin in Local Organisation Landlord $ORGANISATIONAL_LANDLORD_REGISTRATION_NUMBER.")
    }

    @Test
    fun `the banner is also shown on system operator pages while acting`(page: Page) {
        navigator.goLandlordDashboardActingAsLandlord(INDIVIDUAL_LANDLORD_ID)

        val systemOperatorDashboard = navigator.goToSystemOperatorDashboard()

        assertThat(systemOperatorDashboard.actingAsLandlordBanner).containsText("Alexandra Davies")
    }

    @Test
    fun `stopping acting returns to the system operator dashboard without the banner`(page: Page) {
        val dashboard = navigator.goLandlordDashboardActingAsLandlord(INDIVIDUAL_LANDLORD_ID)

        dashboard.actingAsLandlordBanner.stopActingButton.clickAndWait()

        val systemOperatorDashboard = assertPageIs(page, SystemOperatorDashboardPage::class)
        assertThat(systemOperatorDashboard.actingAsLandlordBanner).hasCount(0)
    }

    companion object {
        private const val INDIVIDUAL_LANDLORD_ID = 2L
        private const val ORGANISATIONAL_LANDLORD_ID = 36L

        // The organisational landlord user rows are inserted without explicit IDs, so Beth Admin is the second row
        private const val ORGANISATIONAL_LANDLORD_MEMBER_ID = 2L

        private val INDIVIDUAL_LANDLORD_REGISTRATION_NUMBER =
            RegistrationNumberDataModel(RegistrationNumberType.LANDLORD, 3002001002).toString()
        private val ORGANISATIONAL_LANDLORD_REGISTRATION_NUMBER =
            RegistrationNumberDataModel(RegistrationNumberType.LANDLORD, 1502423343).toString()
    }
}
