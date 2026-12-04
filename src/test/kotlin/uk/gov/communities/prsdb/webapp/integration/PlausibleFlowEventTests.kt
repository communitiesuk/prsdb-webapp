package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.controllers.CookiesController.Companion.COOKIES_ROUTE
import kotlin.test.assertEquals

class PlausibleFlowEventTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `a referrer path containing an HTML comment and script tag still renders the page and sends the Flow event`(page: Page) {
        // Arrange
        val referrerPath = "$COOKIES_ROUTE/%3C!--%3Cscript%3E"

        // Act
        navigator.goToCookiesPageWithReferrerPath(referrerPath)

        // Assert
        // The external Plausible script is blocked in integration tests, so events stay queued on the stub in layout.html
        val flowEventProps = page.evaluate(GET_QUEUED_FLOW_EVENT_PROPS_SCRIPT) as Map<*, *>
        assertEquals("$COOKIES_ROUTE/<!--<script>", flowEventProps["referrer"])
        assertEquals(COOKIES_ROUTE, flowEventProps["currentUrl"])
    }

    companion object {
        private const val GET_QUEUED_FLOW_EVENT_PROPS_SCRIPT =
            "() => Array.from(window.plausible.q).map(args => Array.from(args)).find(args => args[0] === 'Flow')[1].props"
    }
}
