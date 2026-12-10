package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Paragraph
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.PostForm
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class OneLoginConfirmSignOutPage(
    page: Page,
) : BasePage(page, CONFIRM_SIGN_OUT_ROUTE) {
    val signedInAs = Paragraph.byTestId(page, "signed-in-as")
    val form = PostForm(page)
}
