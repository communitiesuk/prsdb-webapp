package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorTeamMembersController
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class SystemOperatorTeamMembersPage(
    page: Page,
    urlArguments: Map<String, String>,
) : BasePage(page, SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(urlArguments["id"]!!.toLong())) {
    val heading = Heading(page.locator("main h1"))
    val administratorsSummaryList =
        TeamMembersPage.TeamMembersSummaryList(page.locator("#${TeamMembersController.ADMINISTRATORS_FRAGMENT}"))

    fun actAsMemberButton(memberName: String) =
        Link.byText(
            administratorsSummaryList.rows.filter(Locator.FilterOptions().setHasText(memberName)),
            "Act as this user",
            selectorOrLocator = "button",
        )
}
