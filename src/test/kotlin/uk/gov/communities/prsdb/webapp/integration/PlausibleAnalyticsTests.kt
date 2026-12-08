package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LETTING_AGENT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_DETAILS_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.CookiesController.Companion.COOKIES_ROUTE
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlausibleAnalyticsTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `a referrer path containing an HTML comment and script tag still renders the page and sends the Flow event`(page: Page) {
        // Arrange
        val referrerPath = "$COOKIES_ROUTE/%3C!--%3Cscript%3E"

        // Act
        navigator.goToCookiesPageWithReferrerPath(referrerPath)

        // Assert
        val flowEventProps = page.getQueuedFlowEventProps()
        assertEquals("$COOKIES_ROUTE/<!--<script>", flowEventProps["referrer"])
        assertEquals(COOKIES_ROUTE, flowEventProps["currentUrl"])
    }

    @Test
    fun `the letting agent property record sends its page view and Flow event with the access token replaced by a placeholder`(
        page: Page,
    ) {
        // Arrange
        val redactedPropertyRecordPath = "/$LANDLORD_PATH_SEGMENT/$LETTING_AGENT_PATH_SEGMENT/$PROPERTY_DETAILS_SEGMENT/:token"

        // Act
        navigator.goToPropertyDetailsLettingAgentView(LETTING_AGENT_ACCESS_TOKEN)

        // Assert
        assertEquals(redactedPropertyRecordPath, page.getQueuedFlowEventProps()["currentUrl"])

        // The blocked Plausible script would call transformRequest with the page URL and same-site referrer it is about to send
        val pageViewPayload = page.evaluate(TRANSFORM_SAME_SITE_PAGE_VIEW_SCRIPT) as Map<*, *>
        assertEquals("http://localhost:$port$redactedPropertyRecordPath", pageViewPayload["u"])
        assertNull(pageViewPayload["r"])
    }

    // The external Plausible script is blocked in integration tests, so events stay queued on the stub in layout.html
    private fun Page.getQueuedFlowEventProps(): Map<*, *> = evaluate(GET_QUEUED_FLOW_EVENT_PROPS_SCRIPT) as Map<*, *>

    companion object {
        private val LETTING_AGENT_ACCESS_TOKEN = UUID.fromString("3334abcd-5678-abcd-1234-567abcd2222a")

        private const val GET_QUEUED_FLOW_EVENT_PROPS_SCRIPT =
            "() => Array.from(window.plausible.q).map(args => Array.from(args)).find(args => args[0] === 'Flow')[1].props"

        private const val TRANSFORM_SAME_SITE_PAGE_VIEW_SCRIPT =
            "() => window.plausible.o.transformRequest({ n: 'pageview', u: location.href, r: location.href })"
    }
}
