package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BackLink
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class AccessibilityStatementPage(
    page: Page,
) : BasePage(page, ACCESSIBILITY_STATEMENT_ROUTE) {
    val backLink = BackLink.default(page)
    val heading = Heading(page.locator("main h1"))
}
