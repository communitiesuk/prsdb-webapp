package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.DateFormPage
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.DateOfBirthStep

class DateOfBirthFormPageAssistedLandlordRegistration(
    page: Page,
) : DateFormPage(page, "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${DateOfBirthStep.ROUTE_SEGMENT}")
