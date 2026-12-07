package uk.gov.communities.prsdb.webapp.integration

import uk.gov.communities.prsdb.webapp.constants.BETA_FEEDBACK_SURVEY_URL
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import kotlin.test.Test

class BetaBannerFeedbackTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the feedback link in a landlord's beta banner links to the beta feedback survey`() {
        val dashboard = navigator.goToLandlordDashboard()
        assertThat(dashboard.betaBanner.giveFeedbackLink).hasAttribute("href", BETA_FEEDBACK_SURVEY_URL)
    }

    @Test
    fun `the feedback link in a local council user's beta banner links to the beta feedback survey`() {
        val dashboard = navigator.goToLocalCouncilDashboard()
        assertThat(dashboard.betaBanner.giveFeedbackLink).hasAttribute("href", BETA_FEEDBACK_SURVEY_URL)
    }
}
