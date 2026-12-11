package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.ACTING_AS_LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.LandlordDashboardBasePage

class ActingAsLandlordDashboardPage(
    page: Page,
) : LandlordDashboardBasePage(page, ACTING_AS_LANDLORD_DASHBOARD_URL)
