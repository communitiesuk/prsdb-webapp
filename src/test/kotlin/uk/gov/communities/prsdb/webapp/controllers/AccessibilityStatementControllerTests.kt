package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_HEADER
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_VALUE
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE

@WebMvcTest(AccessibilityStatementController::class)
class AccessibilityStatementControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @Test
    fun `getAccessibilityStatementPage returns 200 for unauthenticated users`() {
        mvc
            .get(ACCESSIBILITY_STATEMENT_ROUTE)
            .andExpect {
                status { isOk() }
                view { name("accessibilityStatement") }
            }
    }

    @Test
    @WithMockUser
    fun `getAccessibilityStatementPage returns 200 for authenticated users`() {
        mvc
            .get(ACCESSIBILITY_STATEMENT_ROUTE)
            .andExpect {
                status { isOk() }
            }
    }

    // This checks the X-Robots-Tag header on a general public page, not anything specific to the accessibility statement.
    // If this test is ever deleted, add an equivalent controller test for another public page.
    @Test
    fun `getAccessibilityStatementPage response tells search engines not to index the page`() {
        mvc
            .get(ACCESSIBILITY_STATEMENT_ROUTE)
            .andExpect {
                status { isOk() }
                header { string(X_ROBOTS_TAG_HEADER, X_ROBOTS_TAG_VALUE) }
            }
    }
}
