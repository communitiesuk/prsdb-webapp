package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Paragraph
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.PostForm

abstract class ConfirmSignOutBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val signedInAs = Paragraph.byTestId(page, "signed-in-as")
    val form = PostForm(page)
}
