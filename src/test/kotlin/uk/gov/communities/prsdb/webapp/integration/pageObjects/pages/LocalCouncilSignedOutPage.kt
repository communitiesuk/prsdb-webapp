package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class LocalCouncilSignedOutPage(
    page: Page,
) : BasePage(page, LOCAL_COUNCIL_SIGN_OUT_ROUTE) {
    val signInLink = Link.byText(page, "Sign in to the")
}
