package uk.gov.communities.prsdb.webapp.integration.pageObjects.components

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page

class ActingAsLandlordBanner(
    parentLocator: Locator,
) : BaseComponent(parentLocator.locator(SELECTOR)) {
    constructor(page: Page) : this(page.locator("html"))

    val stopActingButton = Button(locator.locator("button", Locator.LocatorOptions().setHasText("Stop acting")))

    companion object {
        const val SELECTOR = "#acting-as-landlord-banner"
    }
}
