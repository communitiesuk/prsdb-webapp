package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Form
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList

abstract class CheckOccupancyAnswersFormPage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val form = Form(page)

    fun confirm() = form.submit()

    val summaryList = CheckOccupancyAnswersPropertyDetailsSummaryList(page)

    class CheckOccupancyAnswersPropertyDetailsSummaryList(
        page: Page,
    ) : SummaryList(page) {
        val occupancyRow = getRow("Occupied by tenants")
        val numberOfHouseholdsRow = getRow("Number of households")
        val numberOfPeopleRow = getRow("Number of people")
        val numberOfBedroomsRow = getRow("Number of bedrooms")
        val rentIncludesBillsRow = getRow("Does the rent include bills?")
        val billsIncludedRow = getRow("Bills included")
        val furnishedStatusRow = getRow("Furnishing type")
        val rentFrequencyRow = getRow("Rent frequency")
        val rentAmountRow = getRow("Rent amount")
    }
}
