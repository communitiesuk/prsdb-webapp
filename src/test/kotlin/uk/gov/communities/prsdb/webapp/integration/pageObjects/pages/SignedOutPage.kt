package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage

class SignedOutPage(
    page: Page,
) : BasePage(page, "/$SIGN_OUT_PATH_SEGMENT")
