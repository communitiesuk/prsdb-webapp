package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyReactivationJourneyPages

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.ReactivatePropertyController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.CardholderDetailsFormBasePage
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.CardholderDetailsStep

class CardholderDetailsFormPagePropertyReactivation(
    page: Page,
    urlArguments: Map<String, String>,
) : CardholderDetailsFormBasePage(
        page,
        ReactivatePropertyController.getPropertyReactivationBasePath(urlArguments["propertyOwnershipId"]!!.toLong()) +
            "/${CardholderDetailsStep.ROUTE_SEGMENT}",
    )
