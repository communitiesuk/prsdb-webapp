package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorTeamMembersController
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Button
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class SystemOperatorTeamMembersPage(
    page: Page,
    urlArguments: Map<String, String>,
) : BasePage(page, SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(urlArguments["id"]!!.toLong())) {
    val heading = Heading(page.locator("main h1"))
    val tabs = TeamMembersPage.TeamMembersTabs(page)
    val administratorsSummaryList =
        TeamMembersPage.TeamMembersSummaryList(page.locator("#${TeamMembersController.ADMINISTRATORS_FRAGMENT}"))
    val editorsSummaryList =
        TeamMembersPage.TeamMembersSummaryList(page.locator("#${TeamMembersController.EDITORS_FRAGMENT}"))

    fun actAsAdministratorButton(memberName: String) = actAsMemberButton(administratorsSummaryList, memberName)

    fun actAsEditorButton(memberName: String) = actAsMemberButton(editorsSummaryList, memberName)

    private fun actAsMemberButton(
        summaryList: TeamMembersPage.TeamMembersSummaryList,
        memberName: String,
    ) = Button(
        summaryList.rows
            .filter(Locator.FilterOptions().setHasText(memberName))
            .locator("button", Locator.LocatorOptions().setHasText("Act as this user")),
    )
}
