package uk.gov.communities.prsdb.webapp.controllers

import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.update.correspondenceAddress.UpdateCorrespondenceAddressJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.LookupAddressStep
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService

@WebMvcTest(LandlordUpdateCorrespondenceAddressController::class)
class LandlordUpdateCorrespondenceAddressControllerTests(
    @Autowired webContext: WebApplicationContext,
) : BasePropertyDetailsUpdateControllerTests(webContext) {
    @MockitoBean
    private lateinit var journeyFactory: UpdateCorrespondenceAddressJourneyFactory

    @MockitoBean
    override lateinit var propertyOwnershipService: PropertyOwnershipService

    @MockitoBean
    override lateinit var stepLifecycleOrchestrator: StepLifecycleOrchestrator.VisitableStepLifecycleOrchestrator

    override val propertyOwnershipId = 1L

    override val updateStepRoute =
        LandlordUpdateCorrespondenceAddressController.getUpdateCorrespondenceAddressFirstStepRoute(propertyOwnershipId)

    override val formContent = "postcode=FA1+1AA&houseNameOrNumber=1"

    override fun stubCreateJourneySteps() {
        whenever(journeyFactory.createJourneySteps(eq(propertyOwnershipId)))
            .thenReturn(
                mapOf(
                    LookupAddressStep.ROUTE_SEGMENT to stepLifecycleOrchestrator,
                ),
            )
    }

    override fun mockCurrentUserNotAuthorisedForProperty() {
        doThrow(ResponseStatusException(HttpStatus.NOT_FOUND))
            .whenever(propertyOwnershipService).throwIfCurrentUserIsNotLandlord(eq(propertyOwnershipId))
    }
}
