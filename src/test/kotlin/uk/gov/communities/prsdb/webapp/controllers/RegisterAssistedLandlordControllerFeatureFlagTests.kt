package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import uk.gov.communities.prsdb.webapp.config.featureFlags.FeatureFlagTestCallingEndpoints
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE

// TODO PDJB-2288: Remove once this 'act as a landlord' feature has been released
class RegisterAssistedLandlordControllerFeatureFlagTests : FeatureFlagTestCallingEndpoints() {
    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `disabled feature hides entry all steps and confirmation`() {
        featureFlagManager.disableFeature(ACT_AS_LANDLORD)
        listOf("", "/privacy-notice", "/name", "/confirmation?journeyId=journey").forEach { path ->
            mvc.get("$ASSISTED_LANDLORD_REGISTRATION_ROUTE$path").andExpect { status { isNotFound() } }
        }
        mvc.post("$ASSISTED_LANDLORD_REGISTRATION_ROUTE/name") { with(csrf()) }.andExpect { status { isNotFound() } }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `enabled feature exposes the assisted entry`() {
        featureFlagManager.enableFeature(ACT_AS_LANDLORD)
        mvc.get(ASSISTED_LANDLORD_REGISTRATION_ROUTE).andExpect { status { is3xxRedirection() } }
    }
}
