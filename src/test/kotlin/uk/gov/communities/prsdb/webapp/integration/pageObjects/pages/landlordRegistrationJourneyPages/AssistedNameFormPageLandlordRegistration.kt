package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.TextFormPage
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.NameStep

class AssistedNameFormPageLandlordRegistration(
    page: Page,
) : TextFormPage(page, "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${NameStep.ROUTE_SEGMENT}")
