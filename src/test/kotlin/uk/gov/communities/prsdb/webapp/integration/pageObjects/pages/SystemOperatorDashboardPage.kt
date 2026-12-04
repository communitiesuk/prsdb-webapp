package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.ActingAsLandlordBanner
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.AuthenticatedHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Button
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class SystemOperatorDashboardPage(
    page: Page,
) : BasePage(page, SYSTEM_OPERATOR_DASHBOARD_URL) {
    val actingAsLandlordBanner = ActingAsLandlordBanner(page)
    val bannerHeading = Heading(page.locator("div.prsd-dashboard-panel h1.govuk-heading-xl"))
    val inviteLocalCouncilAdminButton = Button.byText(page, "Invite a local council admin")
    val metricsButton = Button.byText(page, "View metrics")
    val searchForPropertyButton = Button.byText(page, "Search for a property")
    val searchForLandlordButton = Button.byText(page, "Search for a landlord")
    val registerLandlordButton = Button.byText(page, "Register a landlord")
    val authenticatedHeader = AuthenticatedHeader(page)
}
