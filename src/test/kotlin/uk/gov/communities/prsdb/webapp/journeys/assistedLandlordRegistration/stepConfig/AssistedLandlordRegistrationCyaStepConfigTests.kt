package uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.stepConfig

import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.DEPRECATED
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
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService
import java.time.LocalDate

class AssistedLandlordRegistrationCyaStepConfigTests {
    private val registrationService: LandlordRegistrationService = mock()
    private val config = AssistedLandlordRegistrationCyaStepConfig(registrationService)
    private val state: AssistedLandlordRegistrationState = mock()
    private val addressTask: LandlordAddressTask = mock()
    private val address = AddressDataModel("1 Test Street")
    private val dateOfBirth = LocalDate.of(1980, 1, 2)

    @Test
    fun `afterStepDataIsAdded registers an assisted individual landlord`() {
        // Arrange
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

        val privacyStep: PrivacyNoticeStep = mock()
        whenever(privacyStep.formModel).thenReturn(LandlordPrivacyNoticeFormModel().apply { agreesToPrivacyNotice = true })
        whenever(state.privacyNoticeStep).thenReturn(privacyStep)

        whenever(state.addressTask).thenReturn(addressTask)
        whenever(addressTask.getAddress()).thenReturn(address)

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
}
