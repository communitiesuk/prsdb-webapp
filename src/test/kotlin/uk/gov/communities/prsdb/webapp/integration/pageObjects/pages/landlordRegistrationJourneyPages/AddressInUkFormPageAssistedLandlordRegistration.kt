package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.PageWithYesNoRadios
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AddressInUkStep

class AddressInUkFormPageAssistedLandlordRegistration(
    page: Page,
) : PageWithYesNoRadios(page, "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${AddressInUkStep.ROUTE_SEGMENT}")
