package uk.gov.communities.prsdb.webapp.integration.pageObjects.components

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page

class AuthenticatedHeader(
    parentLocator: Locator,
) : BaseComponent(parentLocator.locator(SELECTOR)) {
    constructor(page: Page) : this(page.locator("html"))

    val oneLoginToggleButton = Button(parentLocator.locator("$SELECTOR .rebranded-cross-service-header__toggle"))
    val oneLoginAccountLink = Link(parentLocator.locator("$SELECTOR a[href='https://home.account.gov.uk/']"))
    val signOutButton = Button(parentLocator.locator("$SELECTOR button:has(.rebranded-one-login-header__nav__link-content--sign-out)"))
    val dashboardNavLink = Link.byText(parentLocator, "Dashboard", selectorOrLocator = ".govuk-service-navigation__link")
    val landlordDashboardNavLink = Link.byText(parentLocator, "Landlord dashboard", selectorOrLocator = ".govuk-service-navigation__link")
    val systemOperatorDashboardNavLink =
        Link.byText(parentLocator, "System operator dashboard", selectorOrLocator = ".govuk-service-navigation__link")
    val manageUsersNavLink = Link.byText(parentLocator, "Manage users", selectorOrLocator = ".govuk-service-navigation__link")
    val manageTeamMembersNavLink = Link.byText(parentLocator, "Manage team members", selectorOrLocator = ".govuk-service-navigation__link")

    companion object {
        const val SELECTOR = ".rebranded-one-login-header"
    }
}
