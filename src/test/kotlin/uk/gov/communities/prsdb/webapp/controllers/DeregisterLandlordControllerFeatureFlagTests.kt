package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.servlet.ModelAndView
import uk.gov.communities.prsdb.webapp.config.featureFlags.FeatureFlagTestCallingEndpoints
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.DeregisterLandlordController.Companion.LANDLORD_DEREGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.landlordDeregistration.LandlordDeregistrationJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.landlordDeregistration.stepConfig.AreYouSureStep
import uk.gov.communities.prsdb.webapp.services.LandlordDeregistrationService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService

// TODO PDJB-2149: Delete this class when the ACTIVE_INACTIVE flag is removed
class DeregisterLandlordControllerFeatureFlagTests : FeatureFlagTestCallingEndpoints() {
    @MockitoBean
    private lateinit var journeyFactory: LandlordDeregistrationJourneyFactory

    @MockitoBean
    private lateinit var landlordDeregistrationService: LandlordDeregistrationService

    @MockitoBean
    private lateinit var userToLandlordService: UserToLandlordService

    @MockitoBean
    private lateinit var stepLifecycleOrchestrator: StepLifecycleOrchestrator.VisitableStepLifecycleOrchestrator

    private val stepPath = "$LANDLORD_DEREGISTRATION_ROUTE/${AreYouSureStep.ROUTE_SEGMENT}"
    private val confirmationPath = "$LANDLORD_DEREGISTRATION_ROUTE/$CONFIRMATION_PATH_SEGMENT"
    private val redirectModelAndView = ModelAndView("redirect:/next")

    @BeforeEach
    fun setUp() {
        whenever(journeyFactory.createJourneySteps())
            .thenReturn(mapOf(AreYouSureStep.ROUTE_SEGMENT to stepLifecycleOrchestrator))
        whenever(stepLifecycleOrchestrator.getStepModelAndView()).thenReturn(redirectModelAndView)
        whenever(stepLifecycleOrchestrator.postStepModelAndView(any())).thenReturn(redirectModelAndView)

        // Makes the confirmation endpoint respond with a 500 when it is reachable, rather than rendering a view
        whenever(landlordDeregistrationService.hasLandlordDeregisteredInThisSession()).thenReturn(true)
        whenever(userToLandlordService.doesCurrentUserHaveLandlord()).thenReturn(true)
    }

    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    @Test
    fun `landlord deregistration journey is available if the active inactive feature flag is disabled`() {
        featureFlagManager.disableFeature(ACTIVE_INACTIVE)

        mvc
            .get(stepPath)
            .andExpect { status { is3xxRedirection() } }
    }

    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    @Test
    fun `landlord deregistration journey is unavailable if the active inactive feature flag is enabled`() {
        featureFlagManager.enableFeature(ACTIVE_INACTIVE)

        mvc
            .get(stepPath)
            .andExpect { status { isNotFound() } }
    }

    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    @Test
    fun `submitting the landlord deregistration journey is available if the active inactive feature flag is disabled`() {
        featureFlagManager.disableFeature(ACTIVE_INACTIVE)

        mvc
            .post(stepPath) {
                param("formData", "")
                with(csrf())
            }.andExpect { status { is3xxRedirection() } }
    }

    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    @Test
    fun `submitting the landlord deregistration journey is unavailable if the active inactive feature flag is enabled`() {
        featureFlagManager.enableFeature(ACTIVE_INACTIVE)

        mvc
            .post(stepPath) {
                param("formData", "")
                with(csrf())
            }.andExpect { status { isNotFound() } }
    }

    @WithMockUser
    @Test
    fun `landlord deregistration confirmation is available if the active inactive feature flag is disabled`() {
        featureFlagManager.disableFeature(ACTIVE_INACTIVE)

        mvc
            .get(confirmationPath)
            .andExpect { status { isInternalServerError() } }
    }

    @WithMockUser
    @Test
    fun `landlord deregistration confirmation is unavailable if the active inactive feature flag is enabled`() {
        featureFlagManager.enableFeature(ACTIVE_INACTIVE)

        mvc
            .get(confirmationPath)
            .andExpect { status { isNotFound() } }
    }
}
