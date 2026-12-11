package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BackLink
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FormWithSectionHeader.SectionHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Link
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.PrivacyNoticeBasePage
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep

class PrivacyNoticePageLandlordRegistration(
    page: Page,
) : PrivacyNoticeBasePage(
        page,
        "${RegisterLandlordController.LANDLORD_REGISTRATION_ROUTE}/${PrivacyNoticeStep.ROUTE_SEGMENT}",
    ) {
    val sectionHeader = SectionHeader(page.locator("main"))
    val privacyNoticeLink = Link.byText(page, "landlord privacy notice (opens in new tab)")
    val backLink = BackLink.default(page)

    fun submitWithoutAgreeing() {
        form.submit()
    }
}
