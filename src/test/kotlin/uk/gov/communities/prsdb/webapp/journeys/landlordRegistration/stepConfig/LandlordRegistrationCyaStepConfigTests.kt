package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.AuthorityUtils
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.LandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.tasks.IdentityTask
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.tasks.IndividualLandlordLocationTask
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.NameStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.LandlordAddressTask
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.DateOfBirthFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.EmailFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.LandlordPrivacyNoticeFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NameFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PhoneNumberFormModel
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService
import uk.gov.communities.prsdb.webapp.services.SecurityContextService
import java.time.LocalDate

class LandlordRegistrationCyaStepConfigTests {
    private val registrationService: LandlordRegistrationService = mock()
    private val securityContextService: SecurityContextService = mock()
    private val config = LandlordRegistrationCyaStepConfig(registrationService, securityContextService, mock(), mock())
    private val state: LandlordRegistrationState = mock()
    private val identityTask: IdentityTask = mock()
    private val addressTask: LandlordAddressTask = mock()
    private val address = AddressDataModel("1 Test Street")
    private val dateOfBirth = LocalDate.of(1980, 1, 2)

    @AfterEach
    fun clearAuthentication() = SecurityContextHolder.clearContext()

    @Test
    fun `assisted registration uses manual identity and preserves operator authentication`() {
        // Arrange
        authenticate("operator", "ROLE_SYSTEM_OPERATOR")
        whenever(state.isAssistedRegistration).thenReturn(true)
        stubContactDetails(includeEmail = false)

        mock<NameStep>().apply {
            whenever(formModel).thenReturn(NameFormModel().apply { name = "Manual landlord" })
            whenever(identityTask.nameStep).thenReturn(this)
        }
        mock<DateOfBirthStep>().apply {
            whenever(formModel).thenReturn(
                DateOfBirthFormModel().apply {
                    day = "2"
                    month = "1"
                    year = "1980"
                },
            )
            whenever(identityTask.dateOfBirthStep).thenReturn(this)
        }

        // Act
        config.afterStepDataIsAdded(state)

        // Assert
        verify(registrationService).registerAssistedIndividualLandlord(
            "Manual landlord",
            "07123456789",
            address,
            dateOfBirth,
            "England or Wales",
            hasAcceptedPrivacyNotice = true,
        )
        verifyNoInteractions(securityContextService)
    }

    @Test
    fun `unassisted registration uses the signed in landlord and refreshes authentication`() {
        // Arrange
        authenticate("landlord", "ROLE_LANDLORD")
        stubContactDetails()

        mock<LandlordTypeStep>().apply { whenever(state.landlordTypeStep).thenReturn(this) }
        whenever(identityTask.getName()).thenReturn("Verified landlord")
        whenever(identityTask.getDateOfBirth()).thenReturn(dateOfBirth)
        whenever(identityTask.getIsIdentityVerified()).thenReturn(true)

        // Act
        config.afterStepDataIsAdded(state)

        // Assert
        verify(registrationService).registerIndividualLandlord(
            "landlord",
            "Verified landlord",
            "landlord@example.com",
            "07123456789",
            address,
            dateOfBirth,
            "England or Wales",
            isVerified = true,
            hasAcceptedPrivacyNotice = true,
        )
        verify(securityContextService).refreshContext()
    }

    private fun authenticate(
        subject: String,
        role: String,
    ) {
        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(subject, "", AuthorityUtils.createAuthorityList(role))
    }

    private fun stubContactDetails(includeEmail: Boolean = true) {
        val privacyStep: PrivacyNoticeStep = mock()
        whenever(state.privacyNoticeStep).thenReturn(privacyStep)
        whenever(privacyStep.formModel).thenReturn(LandlordPrivacyNoticeFormModel().apply { agreesToPrivacyNotice = true })
        whenever(state.identityTask).thenReturn(identityTask)
        if (includeEmail) {
            val emailStep: EmailStep = mock()
            whenever(state.emailStep).thenReturn(emailStep)
            whenever(emailStep.formModel).thenReturn(EmailFormModel().apply { emailAddress = "landlord@example.com" })
        }
        val phoneStep: PhoneNumberStep = mock()
        whenever(state.phoneNumberStep).thenReturn(phoneStep)
        whenever(phoneStep.formModel).thenReturn(PhoneNumberFormModel().apply { phoneNumber = "07123456789" })
        val location: IndividualLandlordLocationTask = mock()
        whenever(state.individualLandlordLocationTask).thenReturn(location)
        whenever(location.addressTask).thenReturn(addressTask)
        whenever(addressTask.getAddress()).thenReturn(address)
    }
}
