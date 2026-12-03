package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BackLink
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchLandlordRegisterPage.Companion.LANDLORD_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.SearchRegisterBasePage

class SystemOperatorSearchLandlordRegisterPage(
    page: Page,
) : SearchRegisterBasePage(page, SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL) {
    fun getLandlordLink(rowIndex: Int) = resultTable.getClickableCell(rowIndex, LANDLORD_COL_INDEX).link

    fun getPropertySearchLink() = Link(noResultErrorMessage.locator("a"))

    val backLink = BackLink.default(page)
}
