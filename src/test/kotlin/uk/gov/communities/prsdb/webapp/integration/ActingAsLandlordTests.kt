package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ActingAsLandlordDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.OutstandingActionsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorTeamMembersPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel

class ActingAsLandlordTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `clicking act as this landlord shows that landlord's dashboard in the acting area`(page: Page) {
        val dashboard = startActingAsLandlord(page)

        assertThat(dashboard.dashboardBannerHeading).containsText(ACTED_AS_LANDLORD_NAME)
    }

    @Test
    fun `the acting as a landlord banner shows the landlord's name and registration number`(page: Page) {
        val dashboard = startActingAsLandlord(page)

        assertThat(dashboard.actingAsLandlordBanner).containsText("Acting as")
        assertThat(dashboard.actingAsLandlordBanner).containsText("$ACTED_AS_LANDLORD_NAME $ACTED_AS_LANDLORD_REGISTRATION_NUMBER.")
    }

    @Test
    fun `the acting as a landlord banner shows the member and organisation when acting as an organisation member`(page: Page) {
        navigator.goToLandlordDetailsAsASystemOperator(ORGANISATION_ID).viewTeamMembersLink.clickAndWait()
        val teamMembersPage =
            assertPageIs(page, SystemOperatorTeamMembersPage::class, mapOf("id" to ORGANISATION_ID.toString()))
        assertThat(teamMembersPage.heading).containsText("Team members for $ORGANISATION_NAME")

        teamMembersPage.actAsMemberButton(ORGANISATION_MEMBER_NAME).clickAndWait()

        val dashboard = assertPageIs(page, ActingAsLandlordDashboardPage::class)
        assertThat(dashboard.actingAsLandlordBanner)
            .containsText("$ORGANISATION_MEMBER_NAME in $ORGANISATION_NAME $ORGANISATION_REGISTRATION_NUMBER.")
    }

    @Test
    fun `following a landlord link while acting stays in the acting area`(page: Page) {
        val dashboard = startActingAsLandlord(page)

        dashboard.outstandingActionsButton.clickAndWait()

        val outstandingActionsPage = assertPageIs(page, OutstandingActionsPage::class)
        assertThat(outstandingActionsPage.actingAsLandlordBanner).containsText(ACTED_AS_LANDLORD_NAME)
    }

    @Test
    fun `the acting as a landlord banner is shown on system operator pages while acting`(page: Page) {
        startActingAsLandlord(page)

        val systemOperatorDashboard = navigator.goToSystemOperatorDashboard()

        assertThat(systemOperatorDashboard.actingAsLandlordBanner).containsText(ACTED_AS_LANDLORD_NAME)
    }

    @Test
    fun `the acting as a landlord banner is not shown when not acting`(page: Page) {
        val systemOperatorDashboard = navigator.goToSystemOperatorDashboard()

        assertThat(systemOperatorDashboard.actingAsLandlordBanner).hasCount(0)
    }

    @Test
    fun `clicking stop acting returns to the system operator dashboard without the banner`(page: Page) {
        val dashboard = startActingAsLandlord(page)

        dashboard.actingAsLandlordBanner.stopActingButton.clickAndWait()

        val systemOperatorDashboard = assertPageIs(page, SystemOperatorDashboardPage::class)
        assertThat(systemOperatorDashboard.actingAsLandlordBanner).hasCount(0)
    }

    @Test
    fun `signing in again stops acting as the landlord`(page: Page) {
        startActingAsLandlord(page)

        navigator.navigate("/oauth2/authorization/one-login")
        val dashboard = navigator.goToLandlordDashboard()

        assertThat(dashboard.actingAsLandlordBanner).hasCount(0)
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
        private val ACTED_AS_LANDLORD_REGISTRATION_NUMBER =
            RegistrationNumberDataModel(RegistrationNumberType.LANDLORD, 3002001002).toString()
        private const val ORGANISATION_ID = 36L
        private const val ORGANISATION_NAME = "Local Organisation Landlord"
        private const val ORGANISATION_MEMBER_NAME = "Beth Admin"
        private val ORGANISATION_REGISTRATION_NUMBER =
            RegistrationNumberDataModel(RegistrationNumberType.LANDLORD, 1502423343).toString()
    }
}
