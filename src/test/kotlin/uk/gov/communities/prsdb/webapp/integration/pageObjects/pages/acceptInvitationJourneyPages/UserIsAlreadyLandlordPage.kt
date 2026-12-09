package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.acceptInvitationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.AcceptOrganisationalLandlordUserInvitationController.Companion.ACCEPT_INVITATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Button
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage
import uk.gov.communities.prsdb.webapp.journeys.acceptOrganisationalLandlordInvitation.steps.UserIsAlreadyLandlordStep

class UserIsAlreadyLandlordPage(
    page: Page,
) : BasePage(page, "$ACCEPT_INVITATION_ROUTE/${UserIsAlreadyLandlordStep.ROUTE_SEGMENT}") {
    val heading = Heading(page.locator("h1"))
    val signOutButton = Button(page.locator("button", Page.LocatorOptions().setHasText("Sign out of GOV.UK One Login")))
}
