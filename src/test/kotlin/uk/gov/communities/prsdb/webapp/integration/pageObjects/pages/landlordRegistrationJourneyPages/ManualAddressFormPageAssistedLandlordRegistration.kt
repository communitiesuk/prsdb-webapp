package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.ManualAddressFormPage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.ManualAddressStep

class ManualAddressFormPageAssistedLandlordRegistration(
    page: Page,
) : ManualAddressFormPage(
        page,
        "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${ManualAddressStep.ROUTE_SEGMENT}",
    )
