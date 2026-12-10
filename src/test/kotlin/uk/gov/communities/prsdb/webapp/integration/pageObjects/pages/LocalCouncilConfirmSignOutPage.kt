package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.PostForm
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class LocalCouncilConfirmSignOutPage(
    page: Page,
) : BasePage(page, LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE) {
    val form = PostForm(page)
}
