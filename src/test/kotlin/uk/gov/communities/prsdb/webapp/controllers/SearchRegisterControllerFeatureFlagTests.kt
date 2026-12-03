package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import uk.gov.communities.prsdb.webapp.config.featureFlags.FeatureFlagTestCallingEndpoints
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController.Companion.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController.Companion.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService

// TODO PDJB-2288: Delete this class when the ACT_AS_LANDLORD flag is removed
class SearchRegisterControllerFeatureFlagTests : FeatureFlagTestCallingEndpoints() {
    @MockitoBean
    private lateinit var landlordService: LandlordService

    @MockitoBean
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    @Test
    fun `system operator search pages are unavailable if the act as landlord feature flag is disabled`() {
        featureFlagManager.disableFeature(ACT_AS_LANDLORD)

        mvc.get(SYSTEM_OPERATOR_SEARCH_LANDLORD_URL).andExpect { status { isNotFound() } }
        mvc.get(SYSTEM_OPERATOR_SEARCH_PROPERTY_URL).andExpect { status { isNotFound() } }
    }

    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    @Test
    fun `system operator search pages are available if the act as landlord feature flag is enabled`() {
        featureFlagManager.enableFeature(ACT_AS_LANDLORD)

        mvc.get(SYSTEM_OPERATOR_SEARCH_LANDLORD_URL).andExpect { status { isOk() } }
        mvc.get(SYSTEM_OPERATOR_SEARCH_PROPERTY_URL).andExpect { status { isOk() } }
    }
}
