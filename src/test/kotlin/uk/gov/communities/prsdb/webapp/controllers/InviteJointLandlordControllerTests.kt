package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.constants.PEOPLE_RESPONSIBLE_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.update.inviteJointLandlord.InviteJointLandlordJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.shared.inviteJointLandlord.InviteJointLandlordStep
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.testHelpers.ActingAsLandlordTestHelper.Companion.createActingSession
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData

@WebMvcTest(InviteJointLandlordController::class)
class InviteJointLandlordControllerTests(
    @Autowired webContext: WebApplicationContext,
) : BasePropertyDetailsUpdateControllerTests(webContext) {
    @MockitoBean
    private lateinit var journeyFactory: InviteJointLandlordJourneyFactory

    @MockitoBean
    private lateinit var jointLandlordInvitationService: JointLandlordInvitationService

    @MockitoBean
    private lateinit var userToLandlordService: UserToLandlordService

    @MockitoBean
    override lateinit var propertyOwnershipService: PropertyOwnershipService

    @MockitoBean
    override lateinit var stepLifecycleOrchestrator: StepLifecycleOrchestrator.VisitableStepLifecycleOrchestrator

    override val propertyOwnershipId = 1L

    override val updateStepRoute =
        InviteJointLandlordController.getInviteJointLandlordRoute(propertyOwnershipId) +
            "/${InviteJointLandlordStep.INVITE_FIRST_ROUTE_SEGMENT}"

    override val formContent = "email=test@example.com"

    private val confirmationRoute =
        InviteJointLandlordController.getInviteJointLandlordRoute(propertyOwnershipId) + "/confirmation"

    private val resendRoute = InviteJointLandlordController.getResendInvitationPath(propertyOwnershipId, 123L)

    override fun stubCreateJourneySteps() {
        whenever(journeyFactory.createJourneySteps(propertyOwnershipId))
            .thenReturn(mapOf(InviteJointLandlordStep.INVITE_FIRST_ROUTE_SEGMENT to stepLifecycleOrchestrator))
    }

    @Test
    fun `getConfirmation returns a redirect for unauthenticated user`() {
        mvc.get(confirmationRoute).andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser
    fun `getConfirmation returns 403 for an unauthorised user`() {
        mvc.get(confirmationRoute).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"], value = LANDLORD_USER)
    fun `getConfirmation returns 404 for a landlord user not authorised to edit the property`() {
        doThrow(ResponseStatusException(HttpStatus.NOT_FOUND))
            .whenever(propertyOwnershipService).throwIfCurrentUserNotAuthorizedToEdit(eq(propertyOwnershipId))

        mvc.get(confirmationRoute).andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"], value = LANDLORD_USER)
    fun `getConfirmation returns 200 for an authorised landlord user`() {
        mvc.get(confirmationRoute).andExpect {
            status { isOk() }
            model { attributeExists("propertyDetailsUrl") }
        }
    }

    @Test
    fun `resendInvitation returns a redirect for unauthenticated user`() {
        mvc
            .get(resendRoute)
            .andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    @WithMockUser
    fun `resendInvitation returns 403 for an unauthorised user`() {
        mvc
            .get(resendRoute)
            .andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"], value = LANDLORD_USER)
    fun `resendInvitation returns 404 for a landlord user not authorised to edit the property`() {
        doThrow(ResponseStatusException(HttpStatus.NOT_FOUND))
            .whenever(propertyOwnershipService).throwIfCurrentUserNotAuthorizedToEdit(eq(propertyOwnershipId))

        mvc
            .get(resendRoute)
            .andExpect {
                status { isNotFound() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"], value = LANDLORD_USER)
    fun `resendInvitation redirects to property details with flash attribute for authorised user`() {
        val mockPropertyOwnership = MockLandlordData.createPropertyOwnership(id = propertyOwnershipId)
        val mockLandlord = MockLandlordData.createIndividualLandlord()

        whenever(propertyOwnershipService.getPropertyOwnership(propertyOwnershipId))
            .thenReturn(mockPropertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser())
            .thenReturn(mockLandlord)
        whenever(jointLandlordInvitationService.resendInvitation(eq(123L), any<PropertyOwnership>(), any<Landlord>()))
            .thenReturn("joint@example.com")

        mvc
            .get(resendRoute)
            .andExpect {
                status { is3xxRedirection() }
                flash { attributeExists("resendInvitationEmail") }
                flash { attribute("resendInvitationEmail", "joint@example.com") }
            }
    }

    @Test
    fun `resendInvitation redirects a system operator acting as a landlord to the acting property details route`() {
        whenever(userRolesService.getLandlordRolesForSubjectId(ACTED_AS_LANDLORD_USER_ID)).thenReturn(listOf(ROLE_INDIVIDUAL_LANDLORD))
        whenever(propertyOwnershipService.getPropertyOwnership(propertyOwnershipId))
            .thenReturn(MockLandlordData.createPropertyOwnership(id = propertyOwnershipId))
        whenever(userToLandlordService.getCurrentLandlordForUser())
            .thenReturn(MockLandlordData.createIndividualLandlord())
        whenever(jointLandlordInvitationService.resendInvitation(eq(123L), any<PropertyOwnership>(), any<Landlord>()))
            .thenReturn("joint@example.com")

        mvc
            .get("/$SYSTEM_OPERATOR_PATH_SEGMENT$resendRoute") {
                session = createActingSession(SYSTEM_OPERATOR_USER_ID, ACTED_AS_LANDLORD_USER_ID)
            }.andExpect {
                redirectedUrl(
                    "/$SYSTEM_OPERATOR_PATH_SEGMENT${PropertyDetailsController.getPropertyDetailsPath(propertyOwnershipId)}" +
                        "#$PEOPLE_RESPONSIBLE_FRAGMENT",
                )
                flash { attribute("resendInvitationEmail", "joint@example.com") }
            }
    }

    companion object {
        private const val SYSTEM_OPERATOR_USER_ID = "system-operator-user-id"
        private const val ACTED_AS_LANDLORD_USER_ID = "landlord-user-id"
    }
}
