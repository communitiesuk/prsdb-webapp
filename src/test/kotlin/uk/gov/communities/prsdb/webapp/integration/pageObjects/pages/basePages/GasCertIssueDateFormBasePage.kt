package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page

open class GasCertIssueDateFormBasePage(
    page: Page,
    urlSegment: String,
) : DateFormPage(page, urlSegment) {
    override val expectedTitleHeading = "When was the gas safety certificate issued?"
}
