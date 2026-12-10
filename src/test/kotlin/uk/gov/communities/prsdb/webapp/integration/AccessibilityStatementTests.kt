package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_HEADER
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_VALUE
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.AccessibilityStatementPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import kotlin.test.assertEquals

class AccessibilityStatementTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `page renders correctly`(page: Page) {
        val accessibilityStatementPage = navigator.goToAccessibilityStatementPage()
        assertThat(accessibilityStatementPage.heading).containsText("Accessibility statement for Register your rental property")
    }

    @Test
    fun `the back link returns to the dashboard when navigated to from its footer`(page: Page) {
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.footer.accessibilityStatementLink.clickAndWait()
        val accessibilityStatementPage = assertPageIs(page, AccessibilityStatementPage::class)
        assertThat(accessibilityStatementPage.backLink).isVisible()
        accessibilityStatementPage.backLink.clickAndWait()
        assertPageIs(page, LandlordDashboardPage::class)
    }

    @Test
    fun `the back link is not shown when navigated to directly`(page: Page) {
        val accessibilityStatementPage = navigator.goToAccessibilityStatementPage()
        assertThat(accessibilityStatementPage.backLink).isHidden()
    }

    // This checks the X-Robots-Tag header on a general public page, not anything specific to the accessibility statement.
    // If this test is ever deleted, add an equivalent integration test for another public page.
    @Test
    fun `page tells search engines not to index it`(page: Page) {
        val response = navigator.navigate(ACCESSIBILITY_STATEMENT_ROUTE)

        assertEquals(X_ROBOTS_TAG_VALUE, response?.headerValue(X_ROBOTS_TAG_HEADER))
        assertPageIs(page, AccessibilityStatementPage::class)
    }
}
