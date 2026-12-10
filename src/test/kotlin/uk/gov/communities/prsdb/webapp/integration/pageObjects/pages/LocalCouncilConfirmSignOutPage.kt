package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.ConfirmSignOutBasePage

class LocalCouncilConfirmSignOutPage(
    page: Page,
) : ConfirmSignOutBasePage(page, LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE)
