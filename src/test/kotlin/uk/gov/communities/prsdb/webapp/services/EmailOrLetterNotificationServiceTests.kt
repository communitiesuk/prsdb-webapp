package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.verify
import uk.gov.communities.prsdb.webapp.constants.enums.NotificationChannel
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import kotlin.test.fail

@ExtendWith(MockitoExtension::class)
class EmailOrLetterNotificationServiceTests {
    private class TestEmail : EmailTemplateModel {
        override val template = EmailTemplate.JOINT_LANDLORD_INVITATION_ACCEPTED_EMAIL

        override fun toHashMap(): HashMap<String, String> = hashMapOf()
    }

    private class TestLetter : LetterTemplateModel {
        override val template = LetterTemplate.FREEHOLDER_ADDED_TO_PROPERTY_LETTER

        override fun toHashMap(): HashMap<String, String> = hashMapOf()
    }

    @Mock
    private lateinit var emailNotificationService: EmailNotificationService<EmailTemplateModel>

    @Mock
    private lateinit var letterNotificationService: LetterNotificationService<LetterTemplateModel>

    private lateinit var emailOrLetterNotificationService: EmailOrLetterNotificationService

    @BeforeEach
    fun setUp() {
        emailOrLetterNotificationService = EmailOrLetterNotificationService(emailNotificationService, letterNotificationService)
    }

    private val email = TestEmail()
    private val letter = TestLetter()
    private val postalAddress = AddressDataModel(singleLineAddress = "Flat 2, 18 Market Street, Bristol, BS1 4DJ")

    @Test
    fun `sendEmailOrLetter emails a recipient with an email address without building a letter`() {
        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = RECIPIENT_NAME,
                emailAddress = RECIPIENT_EMAIL,
                postalAddress = null,
                buildEmail = { email },
                buildLetter = { fail("The letter should not be built") },
            )

        // Assert
        assertEquals(NotificationChannel.EMAIL, channel)
        verify(emailNotificationService).sendEmail(RECIPIENT_EMAIL, email)
        verifyNoInteractions(letterNotificationService)
    }

    @Test
    fun `sendEmailOrLetter emails rather than posts to a recipient with both an email address and a postal address`() {
        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = RECIPIENT_NAME,
                emailAddress = RECIPIENT_EMAIL,
                postalAddress = postalAddress,
                buildEmail = { email },
                buildLetter = { fail("The letter should not be built") },
            )

        // Assert
        assertEquals(NotificationChannel.EMAIL, channel)
        verify(emailNotificationService).sendEmail(RECIPIENT_EMAIL, email)
        verifyNoInteractions(letterNotificationService)
    }

    @Test
    fun `sendEmailOrLetter posts a letter addressed to a recipient without an email address without building an email`() {
        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = RECIPIENT_NAME,
                emailAddress = null,
                postalAddress = postalAddress,
                buildEmail = { fail("The email should not be built") },
                buildLetter = { letter },
            )

        // Assert
        assertEquals(NotificationChannel.LETTER, channel)
        verify(letterNotificationService).sendLetter(
            LetterAddressDataModel(listOf(RECIPIENT_NAME, "Flat 2", "18 Market Street", "Bristol", "BS1 4DJ")),
            letter,
        )
        verifyNoInteractions(emailNotificationService)
    }

    @Test
    fun `sendEmailOrLetter posts a letter to a recipient whose email address is blank`() {
        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = RECIPIENT_NAME,
                emailAddress = " ",
                postalAddress = postalAddress,
                buildEmail = { fail("The email should not be built") },
                buildLetter = { letter },
            )

        // Assert
        assertEquals(NotificationChannel.LETTER, channel)
        verify(letterNotificationService).sendLetter(
            LetterAddressDataModel(listOf(RECIPIENT_NAME, "Flat 2", "18 Market Street", "Bristol", "BS1 4DJ")),
            letter,
        )
        verifyNoInteractions(emailNotificationService)
    }

    @Test
    fun `sendEmailOrLetter throws and sends nothing when the recipient has no email address or postal address`() {
        // Act & Assert
        assertThrows(PrsdbWebException::class.java) {
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = RECIPIENT_NAME,
                emailAddress = null,
                postalAddress = null,
                buildEmail = { email },
                buildLetter = { letter },
            )
        }
        verifyNoInteractions(emailNotificationService, letterNotificationService)
    }

    @Test
    fun `sendEmailOrLetterToLandlord emails an individual landlord with an email address without building a letter`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord(email = RECIPIENT_EMAIL)

        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetterToLandlord(
                landlord = landlord,
                buildEmail = { email },
                buildLetter = { fail("The letter should not be built") },
            )

        // Assert
        assertEquals(NotificationChannel.EMAIL, channel)
        verify(emailNotificationService).sendEmailToLandlord(landlord, email)
        verifyNoInteractions(letterNotificationService)
    }

    @Test
    fun `sendEmailOrLetterToLandlord emails an organisational landlord without building a letter`() {
        // Arrange
        val landlord = MockLandlordData.createOrgLandlord()

        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetterToLandlord(
                landlord = landlord,
                buildEmail = { email },
                buildLetter = { fail("The letter should not be built") },
            )

        // Assert
        assertEquals(NotificationChannel.EMAIL, channel)
        verify(emailNotificationService).sendEmailToLandlord(landlord, email)
        verifyNoInteractions(letterNotificationService)
    }

    @ParameterizedTest
    @NullAndEmptySource
    fun `sendEmailOrLetterToLandlord posts a letter to an individual landlord without an email address`(landlordEmail: String?) {
        // Arrange
        val landlord =
            MockLandlordData.createIndividualLandlord(
                name = RECIPIENT_NAME,
                email = landlordEmail,
                address = MockLandlordData.createAddress(singleLineAddress = "Flat 2, 18 Market Street, Bristol, BS1 4DJ"),
            )

        // Act
        val channel =
            emailOrLetterNotificationService.sendEmailOrLetterToLandlord(
                landlord = landlord,
                buildEmail = { fail("The email should not be built") },
                buildLetter = { letter },
            )

        // Assert
        assertEquals(NotificationChannel.LETTER, channel)
        verify(letterNotificationService).sendLetter(
            LetterAddressDataModel(listOf(RECIPIENT_NAME, "Flat 2", "18 Market Street", "Bristol", "BS1 4DJ")),
            letter,
        )
        verifyNoInteractions(emailNotificationService)
    }

    companion object {
        private const val RECIPIENT_NAME = "Arthur Dent"
        private const val RECIPIENT_EMAIL = "arthur.dent@example.com"
    }
}
