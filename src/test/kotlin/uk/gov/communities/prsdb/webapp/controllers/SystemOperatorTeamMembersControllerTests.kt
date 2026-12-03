package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ORGANISATIONAL_LANDLORD_INVITATION_LIFETIME_IN_DAYS
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole.ADMIN
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.ADMINISTRATORS_FRAGMENT
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.EDITORS_FRAGMENT
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.INVITATIONS_FRAGMENT
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.TeamMembersViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordUserService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createIndividualLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrganisationalLandlordUser

@WebMvcTest(SystemOperatorTeamMembersController::class)
@Import(MessageSourceConfig::class)
class SystemOperatorTeamMembersControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var landlordService: LandlordService

    @MockitoBean
    private lateinit var organisationalLandlordUserService: OrganisationalLandlordUserService

    @MockitoBean
    private lateinit var organisationalLandlordInvitationService: OrganisationalLandlordInvitationService

    @MockitoBean
    private lateinit var actingAsLandlordService: ActingAsLandlordService

    // TODO PDJB-2288: Remove this mock when the ACT_AS_LANDLORD flag is removed
    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    private val orgLandlordId = 2L
    private val individualLandlordId = 3L
    private val unknownLandlordId = 4L
    private val memberId = 7L
    private val orgLandlord = createOrgLandlord(name = "Acme Lettings")
    private val member =
        createOrganisationalLandlordUser(name = "Ann Admin", role = ADMIN, organisationalLandlord = orgLandlord)
            .also { ReflectionTestUtils.setField(it, "id", memberId) }
    private val teamMembersPath = SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(orgLandlordId)

    @BeforeEach
    fun setUp() {
        whenever(landlordService.retrieveLandlordById(orgLandlordId)).thenReturn(orgLandlord)
        whenever(landlordService.retrieveLandlordById(individualLandlordId)).thenReturn(createIndividualLandlord())
        whenever(landlordService.retrieveLandlordById(unknownLandlordId)).thenReturn(null)
        whenever(organisationalLandlordUserService.getOrganisationalLandlordUsers(orgLandlord)).thenReturn(listOf(member))
        whenever(organisationalLandlordInvitationService.getInvitationsForOrganisation(orgLandlord)).thenReturn(emptyList())
        whenever(actingAsLandlordService.canActAsOrganisationMember(member)).thenReturn(true)
        // TODO PDJB-2288: Remove this stub when the ACT_AS_LANDLORD flag is removed
        whenever(featureFlagManager.checkFeature(ACT_AS_LANDLORD)).thenReturn(true)
    }

    @Test
    fun `getTeamMembers returns a redirect for an unauthenticated user`() {
        mvc.get(teamMembersPath).andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser(roles = ["ORG_ADMIN", "LOCAL_COUNCIL_ADMIN"])
    fun `getTeamMembers returns 403 for a user who is not a system operator`() {
        mvc.get(teamMembersPath).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getTeamMembers returns the team members view with the system operator attributes`() {
        val expectedTeamMembers = TeamMembersViewModel.forSystemOperator(listOf(member), emptyList(), orgLandlordId) { true }

        mvc.get(teamMembersPath).andExpect {
            status { isOk() }
            view { name("teamMembers") }
            model {
                attribute("teamMembers", expectedTeamMembers)
                attribute("organisationName", "Acme Lettings")
                attribute("backUrl", LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(orgLandlordId))
                attribute("administratorsTabId", ADMINISTRATORS_FRAGMENT)
                attribute("editorsTabId", EDITORS_FRAGMENT)
                attribute("invitationsTabId", INVITATIONS_FRAGMENT)
                attribute("invitationLifetimeInDays", ORGANISATIONAL_LANDLORD_INVITATION_LIFETIME_IN_DAYS)
                attributeDoesNotExist("inviteTeamMemberUrl")
            }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getTeamMembers renders the organisation heading and an act as this user button without an invite button`() {
        val actAsPath = ActingAsLandlordController.getActAsLandlordPath(orgLandlordId, memberId)

        mvc.get(teamMembersPath).andExpect {
            status { isOk() }
            content { string(containsString("Team members for Acme Lettings")) }
            content { string(containsString("action=\"$actAsPath\"")) }
            content { string(containsString("Act as this user")) }
            content { string(not(containsString("Invite a team member"))) }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getTeamMembers returns 404 for an individual landlord`() {
        mvc.get(SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(individualLandlordId)).andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getTeamMembers returns 404 for an unknown landlord`() {
        mvc.get(SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(unknownLandlordId)).andExpect {
            status { isNotFound() }
        }
    }

    // TODO PDJB-2288: Remove this nested class when the ACT_AS_LANDLORD flag is removed
    @Nested
    inner class BeforePdjb1899ActAsLandlord {
        @BeforeEach
        fun disableActAsLandlord() {
            whenever(featureFlagManager.checkFeature(ACT_AS_LANDLORD)).thenReturn(false)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getTeamMembers returns 404`() {
            mvc.get(teamMembersPath).andExpect {
                status { isNotFound() }
            }
        }
    }
}
