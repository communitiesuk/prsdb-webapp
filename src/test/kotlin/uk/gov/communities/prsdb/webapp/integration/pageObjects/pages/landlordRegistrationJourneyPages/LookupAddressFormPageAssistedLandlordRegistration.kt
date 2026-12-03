package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.LookupAddressFormPage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.LookupAddressStep

class LookupAddressFormPageAssistedLandlordRegistration(
    page: Page,
) : LookupAddressFormPage(
        page,
        "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${LookupAddressStep.ROUTE_SEGMENT}",
    )
