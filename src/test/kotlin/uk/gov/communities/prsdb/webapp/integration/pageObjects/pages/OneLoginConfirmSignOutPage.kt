package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.ConfirmSignOutBasePage

class OneLoginConfirmSignOutPage(
    page: Page,
) : ConfirmSignOutBasePage(page, CONFIRM_SIGN_OUT_ROUTE)
