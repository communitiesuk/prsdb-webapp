package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.LandlordDashboardBasePage

class LandlordDashboardPage(
    page: Page,
) : LandlordDashboardBasePage(page, LANDLORD_DASHBOARD_URL)
