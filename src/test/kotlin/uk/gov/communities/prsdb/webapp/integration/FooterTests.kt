package uk.gov.communities.prsdb.webapp.integration

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.constants.WITH_BACK_URL_PARAMETER_NAME
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CookiesController.Companion.COOKIES_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import java.util.regex.Pattern

class FooterTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the cookies link points to the cookies page`() {
        val dashboard = navigator.goToLandlordDashboard()

        val cookiesHrefPattern = Pattern.compile("^$COOKIES_ROUTE\\?$WITH_BACK_URL_PARAMETER_NAME=\\d+$")

        assertThat(dashboard.footer.cookiesLink).hasAttribute("href", cookiesHrefPattern)
    }

    @Test
    fun `the accessibility statement link points to the accessibility statement page`() {
        val dashboard = navigator.goToLandlordDashboard()

        val accessibilityStatementHrefPattern =
            Pattern.compile("^$ACCESSIBILITY_STATEMENT_ROUTE\\?$WITH_BACK_URL_PARAMETER_NAME=\\d+$")

        assertThat(dashboard.footer.accessibilityStatementLink).hasAttribute("href", accessibilityStatementHrefPattern)
    }

    @Test
    fun `the email link points to the contact email address`() {
        val dashboard = navigator.goToLandlordDashboard()
        assertThat(dashboard.footer.emailLink).hasAttribute("href", "mailto:registerrentalproperty@communities.gov.uk")
    }

    @Test
    fun `the privacy notice link points to the GOV UK landlord privacy notice`() {
        val dashboard = navigator.goToLandlordDashboard()
        assertThat(dashboard.footer.privacyNoticeLink).hasAttribute("href", LANDLORD_PRIVACY_NOTICE_URL)
    }
}
