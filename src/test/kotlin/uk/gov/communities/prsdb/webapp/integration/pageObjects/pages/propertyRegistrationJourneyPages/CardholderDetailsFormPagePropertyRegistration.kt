package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.RegisterPropertyController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.CardholderDetailsFormBasePage
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.CardholderDetailsStep

class CardholderDetailsFormPagePropertyRegistration(
    page: Page,
) : CardholderDetailsFormBasePage(page, "${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${CardholderDetailsStep.ROUTE_SEGMENT}")
