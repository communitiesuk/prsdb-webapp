package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.LandlordDetailsController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Button
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.LandlordDetailsBasePage

class SystemOperatorViewLandlordDetailsPage(
    page: Page,
    urlArguments: Map<String, String>,
) : LandlordDetailsBasePage(page, LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(urlArguments["id"]!!.toLong())) {
    override val expectedTitleHeading
        get() = "Landlord record for ${page.locator("h1").first().textContent().trim()}"

    val actAsLandlordButton = Button.byText(page, "Act as this landlord")
    val viewTeamMembersLink = Link.byText(page, "View team members")
}
