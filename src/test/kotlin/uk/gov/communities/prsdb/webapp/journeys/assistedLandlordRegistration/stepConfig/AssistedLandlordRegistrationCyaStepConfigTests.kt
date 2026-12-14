package uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.stepConfig

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.DEPRECATED
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.states.AssistedLandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.DateOfBirthStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PhoneNumberStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.NameStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.LandlordAddressTask
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.DateOfBirthFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.LandlordPrivacyNoticeFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NameFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PhoneNumberFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService
import java.time.LocalDate
import kotlin.test.assertEquals

class AssistedLandlordRegistrationCyaStepConfigTests {
    private val registrationService: LandlordRegistrationService = mock()
    private val featureFlagManager: FeatureFlagManager = mock()
    private val config = AssistedLandlordRegistrationCyaStepConfig(registrationService, featureFlagManager)
    private val state: AssistedLandlordRegistrationState = mock()
    private val addressTask: LandlordAddressTask = mock()
    private val address = AddressDataModel("1 Test Street")
    private val dateOfBirth = LocalDate.of(1980, 1, 2)

    @Test
    fun `afterStepDataIsAdded registers an assisted individual landlord`() {
        // Arrange
        stubLandlordDetails(address)

        val privacyStep: PrivacyNoticeStep = mock()
        whenever(privacyStep.formModel).thenReturn(LandlordPrivacyNoticeFormModel().apply { agreesToPrivacyNotice = true })
        whenever(state.privacyNoticeStep).thenReturn(privacyStep)

        // Act
        config.afterStepDataIsAdded(state)

        // Assert
        verify(registrationService).registerAssistedIndividualLandlord(
            name = "Manual landlord",
            phoneNumber = "07123456789",
            address = address,
            dateOfBirth = dateOfBirth,
            countryOfResidence = DEPRECATED,
            hasAcceptedPrivacyNotice = true,
        )
    }

    @Test
    fun `getStepSpecificContent shows the home address on multiple lines`() {
        // Arrange
        // TODO PDJB-2006: Remove this stub when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        whenever(featureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)).thenReturn(true)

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
            whenever(featureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)).thenReturn(false)
        }

        @Test
        fun `getStepSpecificContent shows the home address on one line`() {
            // Arrange & Act
            val homeAddressRow = getHomeAddressRow()

            // Assert
            assertEquals("1 Test Street, Test Town, TT1 1TT", homeAddressRow.fieldValue)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun getHomeAddressRow(): SummaryListRowViewModel {
        stubLandlordDetails(AddressDataModel("1 Test Street, Test Town, TT1 1TT"))
        whenever(addressTask.addressInUkStep).thenReturn(mock())
        whenever(state.getCyaJourneyId(any())).thenReturn("cya-journey-id")

        val summaryList = config.getStepSpecificContent(state)["summaryListData"] as List<SummaryListRowViewModel>
        return summaryList.single { it.fieldHeading == "registerAsALandlord.checkAnswers.rowHeading.homeAddress" }
    }

    private fun stubLandlordDetails(landlordAddress: AddressDataModel) {
        val nameStep: NameStep = mock()
        whenever(nameStep.formModel).thenReturn(NameFormModel().apply { name = "Manual landlord" })
        whenever(state.nameStep).thenReturn(nameStep)

        val dateOfBirthStep: DateOfBirthStep = mock()
        whenever(dateOfBirthStep.formModel).thenReturn(
            DateOfBirthFormModel().apply {
                day = "2"
                month = "1"
                year = "1980"
            },
        )
        whenever(state.dateOfBirthStep).thenReturn(dateOfBirthStep)

        val phoneStep: PhoneNumberStep = mock()
        whenever(phoneStep.formModel).thenReturn(PhoneNumberFormModel().apply { phoneNumber = "07123456789" })
        whenever(state.phoneNumberStep).thenReturn(phoneStep)

        whenever(state.addressTask).thenReturn(addressTask)
        whenever(addressTask.getAddress()).thenReturn(landlordAddress)
    }
}
