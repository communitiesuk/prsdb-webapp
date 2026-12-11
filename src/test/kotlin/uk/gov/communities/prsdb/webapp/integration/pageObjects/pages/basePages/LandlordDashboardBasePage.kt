package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.ActingAsLandlordBanner
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.AuthenticatedHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BetaBanner
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Button
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FeatureFlagOverrideBanner
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Footer
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.InactiveLandlordNotificationBanner
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.NotificationBanner

abstract class LandlordDashboardBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val authenticatedHeader = AuthenticatedHeader(page)
    val betaBanner = BetaBanner(page)
    val featureFlagOverrideBanner = FeatureFlagOverrideBanner(page)
    val actingAsLandlordBanner = ActingAsLandlordBanner(page)
    val dashboardBannerHeading = Heading(page.locator("div.prsd-dashboard-panel h1.govuk-heading-xl"))
    val dashboardBannerSubHeading = Heading(page.locator("div.prsd-dashboard-panel div.govuk-body-l"))
    val registerPropertyButton = Button.byText(page, "Register a property")
    val viewIncompletePropertiesButton = Button.byText(page, "Incomplete property details")
    val viewPropertyRecordsButton = Button.byText(page, "View your property records")
    val viewLandlordRecordButton = Button.byText(page, "View your landlord record")

    // TODO PDJB-2006: Remove addComplianceInformationButton when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    val addComplianceInformationButton = Button.byText(page, "Compliance actions")
    val outstandingActionsButton = Button.byText(page, "Outstanding actions")
    val notificationBanner = DashboardNotificationBanner(page)
    val inactiveLandlordNotificationBanner = InactiveLandlordNotificationBanner(page)

    val footer = Footer(page)

    class DashboardNotificationBanner(
        page: Page,
    ) : NotificationBanner(page) {
        // TODO PDJB-2006: Remove incompletePropertiesLink when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        val incompletePropertiesLink =
            Link.byText(
                page,
                "View incomplete property details",
                selectorOrLocator = ".govuk-notification-banner__link",
            )

        // TODO PDJB-2006: Remove complianceActionsLink when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        val complianceActionsLink =
            Link.byText(
                page,
                "View compliance actions",
                selectorOrLocator = ".govuk-notification-banner__link",
            )
        val outstandingActionsLink =
            Link.byText(
                page,
                "View outstanding actions",
                selectorOrLocator = ".govuk-notification-banner__link",
            )
    }
}
