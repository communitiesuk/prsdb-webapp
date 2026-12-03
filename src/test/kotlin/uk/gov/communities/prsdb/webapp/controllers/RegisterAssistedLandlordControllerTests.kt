package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.AssistedLandlordRegistrationJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.services.AssistedLandlordRegistrationConfirmationService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.Instant
import java.time.LocalDate

@WebMvcTest(RegisterAssistedLandlordController::class)
class RegisterAssistedLandlordControllerTests(
    @Autowired webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var journeyFactory: AssistedLandlordRegistrationJourneyFactory

    @MockitoBean
    private lateinit var confirmationService: AssistedLandlordRegistrationConfirmationService

    @MockitoBean
    private lateinit var landlordService: LandlordService

    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    @Test
    fun `unauthenticated users cannot start assisted registration`() {
        mvc.get(ASSISTED_LANDLORD_REGISTRATION_ROUTE).andExpect { status { is3xxRedirection() } }
        verifyNoInteractions(journeyFactory)
    }

    @Test
    @WithMockUser(roles = ["LANDLORD"])
    fun `landlords cannot access assisted registration journey steps, submission, or confirmation`() {
        listOf("", "/${PrivacyNoticeStep.ROUTE_SEGMENT}", "/$CONFIRMATION_PATH_SEGMENT").forEach { path ->
            mvc.get("$ASSISTED_LANDLORD_REGISTRATION_ROUTE$path").andExpect { status { isForbidden() } }
        }

        mvc
            .post("$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}") {
                with(csrf())
            }.andExpect { status { isForbidden() } }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR", "LANDLORD"])
    fun `multi role operators can start an assisted journey`() {
        mvc.get(ASSISTED_LANDLORD_REGISTRATION_ROUTE).andExpect {
            redirectedUrl("$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}")
        }
    }

    @Test
    @WithMockUser(username = "operator", roles = ["SYSTEM_OPERATOR"])
    fun `confirmation displays the registration number of the latest landlord in the session`() {
        val landlordId = 123L
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(confirmationService.getLastLandlordRegisteredThisSession()).thenReturn(landlordId)
        whenever(landlordService.retrieveLandlordById(landlordId)).thenReturn(landlord)

        repeat(2) {
            mvc.get(ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE).andExpect {
                status { isOk() }
                view { name("registerAsALandlordConfirmation") }
                model {
                    attribute(
                        "registrationNumber",
                        RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
                    )
                }
            }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `confirmation returns a 400 error if there's no landlord in session`() {
        whenever(confirmationService.getLastLandlordRegisteredThisSession()).thenReturn(null)

        mvc.get(ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE).andExpect { status { isBadRequest() } }
        verifyNoInteractions(landlordService)
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `confirmation returns a 400 error if the landlord in session doesn't exist in the database`() {
        whenever(confirmationService.getLastLandlordRegisteredThisSession()).thenReturn(123L)

        mvc.get(ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE).andExpect { status { isBadRequest() } }
        verify(landlordService).retrieveLandlordById(123L)
    }

    // TODO PDJB-2149: Remove the feature flag checks from these tests and remove mention of the flag in the test names
    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `confirmation includes scheduled deactivation date 3 months after landlord creation`() {
        val landlordId = 123L
        val landlord = MockLandlordData.createIndividualLandlord(createdDate = Instant.parse("2026-08-31T12:00:00Z"))
        whenever(confirmationService.getLastLandlordRegisteredThisSession()).thenReturn(landlordId)
        whenever(landlordService.retrieveLandlordById(landlordId)).thenReturn(landlord)
        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)

        mvc.get(ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE).andExpect {
            status { isOk() }
            model {
                attribute("scheduledDeactivationDate", LocalDate.of(2026, 11, 30))
            }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `confirmation does not include scheduled deactivation date when active inactive disabled`() {
        val landlordId = 123L
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(confirmationService.getLastLandlordRegisteredThisSession()).thenReturn(landlordId)
        whenever(landlordService.retrieveLandlordById(landlordId)).thenReturn(landlord)
        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(false)

        mvc.get(ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE).andExpect {
            status { isOk() }
            model {
                attributeDoesNotExist("scheduledDeactivationDate")
            }
        }
    }
}
