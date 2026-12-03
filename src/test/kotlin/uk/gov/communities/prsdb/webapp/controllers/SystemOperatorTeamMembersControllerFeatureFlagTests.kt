package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import uk.gov.communities.prsdb.webapp.config.featureFlags.FeatureFlagTestCallingEndpoints
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordUserService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord

// TODO PDJB-1828: Delete this class when the MULTI_USER_ORGANISATIONS flag is removed
class SystemOperatorTeamMembersControllerFeatureFlagTests : FeatureFlagTestCallingEndpoints() {
    @MockitoBean
    private lateinit var landlordService: LandlordService

    @MockitoBean
    private lateinit var organisationalLandlordUserService: OrganisationalLandlordUserService

    @MockitoBean
    private lateinit var organisationalLandlordInvitationService: OrganisationalLandlordInvitationService

    @MockitoBean
    private lateinit var actingAsLandlordService: ActingAsLandlordService

    private val teamMembersPath = SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(1L)

    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    @Test
    fun `system operator team members page is unavailable if the multi-user organisations feature flag is disabled`() {
        featureFlagManager.disableFeature(MULTI_USER_ORGANISATIONS)

        mvc
            .get(teamMembersPath)
            .andExpect { status { isNotFound() } }
    }

    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    @Test
    fun `system operator team members page is available if the multi-user organisations feature flag is enabled`() {
        featureFlagManager.enableFeature(MULTI_USER_ORGANISATIONS)
        featureFlagManager.enableFeature(ACT_AS_LANDLORD)
        whenever(landlordService.retrieveLandlordById(1L)).thenReturn(createOrgLandlord())

        mvc
            .get(teamMembersPath)
            .andExpect { status { isOk() } }
    }
}
