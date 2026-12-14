package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.context.MessageSource
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.LandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.tasks.IdentityTask
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.OrgCompaniesHouseDetailsHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AddressInUkStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.LandlordAddressTask
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.EmailFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PhoneNumberFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService
import uk.gov.communities.prsdb.webapp.services.SecurityContextService
import uk.gov.communities.prsdb.webapp.services.UserRolesService
import java.time.LocalDate
import kotlin.test.assertEquals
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

    @Mock
    lateinit var mockFeatureFlagManager: FeatureFlagManager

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

    @Test
    fun `getStepSpecificContent shows an individual landlord's home address on multiple lines`() {
        // Arrange
        // TODO PDJB-2006: Remove this stub when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        whenever(mockFeatureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)).thenReturn(true)

        // Act
        val homeAddressRow = getHomeAddressRow()

        // Assert
        assertEquals(listOf("1 Test Street", "Test Town", "TT1 1TT", "England"), homeAddressRow.fieldValue)
    }

    // TODO PDJB-2006: Delete this nested class when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    @Nested
    inner class PropertyRegistrationPhaseThreeDisabled {
        @BeforeEach
        fun setUp() {
            whenever(mockFeatureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)).thenReturn(false)
        }

        @Test
        fun `getStepSpecificContent shows an individual landlord's home address on one line`() {
            // Act
            val homeAddressRow = getHomeAddressRow()

            // Assert
            assertEquals("1 Test Street, Test Town, TT1 1TT", homeAddressRow.fieldValue)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun getHomeAddressRow(): SummaryListRowViewModel {
        val landlordTypeStep: LandlordTypeStep = mock()
        whenever(landlordTypeStep.outcome).thenReturn(LandlordTypeMode.INDIVIDUAL)
        whenever(mockState.landlordTypeStep).thenReturn(landlordTypeStep)

        val identityTask: IdentityTask = mock()
        whenever(identityTask.getIsIdentityVerified()).thenReturn(true)
        whenever(identityTask.getName()).thenReturn("Test Landlord")
        whenever(identityTask.getDateOfBirth()).thenReturn(LocalDate.of(1980, 1, 2))
        whenever(mockState.identityTask).thenReturn(identityTask)

        val emailStep: EmailStep = mock()
        whenever(emailStep.formModel).thenReturn(EmailFormModel().apply { emailAddress = "test@example.com" })
        whenever(mockState.emailStep).thenReturn(emailStep)

        val phoneNumberStep: PhoneNumberStep = mock()
        whenever(phoneNumberStep.formModel).thenReturn(PhoneNumberFormModel().apply { phoneNumber = "07123456789" })
        whenever(mockState.phoneNumberStep).thenReturn(phoneNumberStep)

        val addressTask: LandlordAddressTask = mock()
        whenever(addressTask.getAddress()).thenReturn(AddressDataModel("1 Test Street, Test Town, TT1 1TT"))
        whenever(addressTask.addressInUkStep).thenReturn(mock<AddressInUkStep>())
        whenever(mockState.individualLandlordAddressTask).thenReturn(addressTask)

        whenever(mockState.getCyaJourneyId(any())).thenReturn("cya-journey-id")

        val summaryList = setupStepConfig().getStepSpecificContent(mockState)["summaryListData"] as List<SummaryListRowViewModel>
        return summaryList.single { it.fieldHeading == "registerAsALandlord.checkAnswers.rowHeading.homeAddress" }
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
            mockFeatureFlagManager,
        )

    companion object {
        private const val USERNAME = "user-subject-id"
    }
}
