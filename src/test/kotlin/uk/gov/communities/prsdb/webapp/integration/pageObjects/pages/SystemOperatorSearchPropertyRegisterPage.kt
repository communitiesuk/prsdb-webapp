package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BackLink
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchPropertyRegisterPage.Companion.PROPERTY_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.SearchRegisterBasePage

class SystemOperatorSearchPropertyRegisterPage(
    page: Page,
) : SearchRegisterBasePage(page, SearchRegisterController.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL) {
    fun getPropertyLink(rowIndex: Int) = resultTable.getClickableCell(rowIndex, PROPERTY_COL_INDEX).link

    fun getLandlordSearchLink() = Link(noResultErrorMessage.locator("a"))

    val backLink = BackLink.default(page)
}
