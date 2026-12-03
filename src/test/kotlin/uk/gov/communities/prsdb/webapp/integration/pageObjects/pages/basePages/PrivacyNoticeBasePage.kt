package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Checkboxes
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.PostForm

abstract class PrivacyNoticeBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val form = PrivacyNoticeForm(page)

    fun agreeAndSubmit() {
        form.iAgreeCheckbox.check()
        form.submit()
    }

    class PrivacyNoticeForm(
        page: Page,
    ) : PostForm(page) {
        val iAgreeCheckbox = Checkboxes(locator).getCheckbox("true")
    }
}
