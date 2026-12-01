package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.PostForm

abstract class CheckAnswersLandlordRegistrationBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    override val expectedTitleHeading = "Check your answers before sending your application"

    val form = PostForm(page)

    fun confirmAndSubmit() {
        form.submit()
    }
}
