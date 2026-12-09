package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import org.springframework.context.MessageSource
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.LandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.OrgCompaniesHouseDetailsHelper
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService
import uk.gov.communities.prsdb.webapp.services.SecurityContextService
import uk.gov.communities.prsdb.webapp.services.UserRolesService
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@ExtendWith(MockitoExtension::class)
class LandlordRegistrationCyaStepConfigTests {
    @Mock
    lateinit var mockLandlordRegistrationService: LandlordRegistrationService

    @Mock
    lateinit var mockSecurityContextService: SecurityContextService

    @Mock
    lateinit var mockMessageSource: MessageSource

    @Mock
    lateinit var mockOrgCompaniesHouseDetailsHelper: OrgCompaniesHouseDetailsHelper

    @Mock
    lateinit var mockUserRolesService: UserRolesService

    @Mock
    lateinit var mockState: LandlordRegistrationState

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `beforeAttemptingToReachStep returns true when the user is not a landlord`() {
        setAuthenticatedUser()
        whenever(mockUserRolesService.getUserHasLandlordRole(USERNAME)).thenReturn(false)

        assertTrue(setupStepConfig().beforeAttemptingToReachStep(mockState))
    }

    @Test
    fun `beforeAttemptingToReachStep returns false when the user is already a landlord`() {
        setAuthenticatedUser()
        whenever(mockUserRolesService.getUserHasLandlordRole(USERNAME)).thenReturn(true)

        assertFalse(setupStepConfig().beforeAttemptingToReachStep(mockState))
    }

    private fun setAuthenticatedUser() {
        SecurityContextHolder.getContext().authentication = TestingAuthenticationToken(USERNAME, null)
    }

    private fun setupStepConfig() =
        LandlordRegistrationCyaStepConfig(
            mockLandlordRegistrationService,
            mockSecurityContextService,
            mockMessageSource,
            mockOrgCompaniesHouseDetailsHelper,
            mockUserRolesService,
        )

    companion object {
        private const val USERNAME = "user-subject-id"
    }
}
