package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BackLink
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FormWithSectionHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.TextInput

abstract class CardholderDetailsFormBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val heading = Heading(page.locator("h1"))
    val backLink = BackLink.default(page)
    val form = CardholderDetailsForm(page)

    fun submitName(
        firstName: String,
        lastName: String,
    ) {
        form.firstNameInput.fill(firstName)
        form.lastNameInput.fill(lastName)
        form.submit()
    }

    class CardholderDetailsForm(
        page: Page,
    ) : FormWithSectionHeader(page) {
        val firstNameInput = TextInput.textByFieldName(locator, "firstName")
        val lastNameInput = TextInput.textByFieldName(locator, "lastName")
    }
}
