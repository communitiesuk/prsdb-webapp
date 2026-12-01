package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.PhoneNumberFormPage
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PhoneNumberStep

class AssistedPhoneNumberFormPageLandlordRegistration(
    page: Page,
) : PhoneNumberFormPage(
        page,
        "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${PhoneNumberStep.ROUTE_SEGMENT}",
    )
