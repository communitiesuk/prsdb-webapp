package uk.gov.communities.prsdb.webapp.integration

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat

class LandlordPrivacyNoticeTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the footer privacy notice link goes to the GOV UK landlord privacy notice`() {
        val dashboard = navigator.goToLandlordDashboard()
        assertThat(dashboard.footer.privacyNoticeLink).hasAttribute("href", LANDLORD_PRIVACY_NOTICE_URL)
    }
}
