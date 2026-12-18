package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.Response
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.RequestOptions
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.communities.prsdb.webapp.config.security.ContentSecurityPolicy
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CROSS_ORIGIN_OPENER_POLICY
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CROSS_ORIGIN_RESOURCE_POLICY
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.PERMISSIONS_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LettingAgentPropertyDetailsController
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import java.util.UUID
import kotlin.test.assertEquals

class ContentHeadersTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Autowired
    private lateinit var contentSecurityPolicy: ContentSecurityPolicy

    @Test
    fun `the landlord dashboard has the expected content headers`(page: Page) {
        val healthAssets = mutableListOf<String>()
        page.onRequest { if (it.url().contains("/systemHealth.")) healthAssets.add(it.url()) }
        val response = page.responseFor(LANDLORD_DASHBOARD_URL) { navigator.goToLandlordDashboard() }

        assertExpectedContentHeaders(response.allHeaders())
        assertEquals(emptyList(), healthAssets)
    }

    @Test
    fun `the local council dashboard has the expected content headers`(page: Page) {
        val response = page.responseFor(LOCAL_COUNCIL_DASHBOARD_URL) { navigator.goToLocalCouncilDashboard() }

        assertExpectedContentHeaders(response.allHeaders())
    }

    @Test
    fun `the system operator dashboard has the expected content headers`(page: Page) {
        val response = page.responseFor(SYSTEM_OPERATOR_DASHBOARD_URL) { navigator.goToSystemOperatorDashboard() }

        assertExpectedContentHeaders(response.allHeaders())
    }

    @Test
    fun `system health allows fullscreen while refreshing charts`(page: Page) {
        navigator.goToSystemOperatorDashboard()
        val images = "**/system-health/images/*"
        val first = page.waitForResponse(images) { page.getByText("View system health").click() }
        assertEquals("image/png", first.headerValue("content-type"))
        val warning = page.getByText("Unable to refresh the dashboard")
        assertThat(warning).isHidden()
        val fullscreen = page.locator("#fullscreen")
        assertThat(fullscreen).hasText("Fullscreen")
        fullscreen.click()
        assertThat(fullscreen).hasText("Exit fullscreen")
        page.locator("#refresh").selectOption("0")
        page.waitForLoadState()
        val refreshed = page.waitForResponse(images) { page.locator("#hours").selectOption("6") }
        assertEquals("image/png", refreshed.headerValue("content-type"))
        assertThat(warning).isHidden()
        assertThat(page.locator("#system-health:fullscreen")).isVisible()
        fullscreen.click()
        assertThat(fullscreen).hasText("Fullscreen")
    }

    @Test
    fun `the letting agent view of a property record has the expected content headers`(page: Page) {
        val path = LettingAgentPropertyDetailsController.getLettingAgentPropertyDetailsPath(LETTING_AGENT_ACCESS_TOKEN)

        val response = page.responseFor(path) { navigator.goToPropertyDetailsLettingAgentView(LETTING_AGENT_ACCESS_TOKEN) }

        assertExpectedContentHeaders(response.allHeaders())
    }

    @Test
    fun `the identity verification endpoint has the expected content headers`(page: Page) {
        // The endpoint redirects to One Login, so the redirect response itself is checked rather than following it
        val response =
            page.request().get(
                "http://localhost:$port$ID_VERIFICATION_AUTHORIZATION_ROUTE",
                RequestOptions.create().setMaxRedirects(0),
            )

        assertExpectedContentHeaders(response.headers())
        response.dispose()
    }

    private fun Page.responseFor(
        path: String,
        navigate: () -> Unit,
    ): Response = waitForResponse({ it.url().endsWith(path) }) { navigate() }

    private fun assertExpectedContentHeaders(headers: Map<String, String>) {
        val policyWithoutNonce = headers["content-security-policy"]?.replace(NONCE_REGEX, "'nonce-'")
        assertEquals(contentSecurityPolicy.directives, policyWithoutNonce)
        assertEquals(PERMISSIONS_POLICY_DIRECTIVES, headers["permissions-policy"])
        assertEquals(CROSS_ORIGIN_OPENER_POLICY.policy, headers["cross-origin-opener-policy"])
        assertEquals(CROSS_ORIGIN_RESOURCE_POLICY.policy, headers["cross-origin-resource-policy"])
    }

    companion object {
        private val LETTING_AGENT_ACCESS_TOKEN = UUID.fromString("3334abcd-5678-abcd-1234-567abcd2222a")

        private const val ID_VERIFICATION_AUTHORIZATION_ROUTE = "/id-verification/oauth2/authorize/one-login"

        private val NONCE_REGEX = Regex("'nonce-[^']+'")
    }
}
