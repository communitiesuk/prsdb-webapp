package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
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
}
