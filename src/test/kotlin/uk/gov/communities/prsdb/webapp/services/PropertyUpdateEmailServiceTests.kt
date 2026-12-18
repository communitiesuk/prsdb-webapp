package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.exceptions.PersistentLetterSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.net.URI

@ExtendWith(MockitoExtension::class)
class PropertyUpdateEmailServiceTests {
    @Mock
    private lateinit var mockPropertyOwnershipService: PropertyOwnershipService

    @Mock
    private lateinit var mockUserToLandlordService: UserToLandlordService

    @Mock
    private lateinit var mockAbsoluteUrlProvider: AbsoluteUrlProvider

    @Mock
    private lateinit var mockUpdateEmailService: EmailNotificationService<PropertyUpdateConfirmation>

    @Mock
    private lateinit var mockLettingAgentRemovedEmailService:
        EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    @Mock
    private lateinit var mockLetterNotificationService: LetterNotificationService<LetterTemplateModel>

    private val propertyId = 123L
    private val bullets = listOf("The ownership type")
    private val updatedMessage = "The property was made unoccupied"

    private lateinit var notifier: PropertyUpdateEmailService

    @BeforeEach
    fun setUp() {
        notifier =
            PropertyUpdateEmailService(
                mockPropertyOwnershipService,
                mockUserToLandlordService,
                mockAbsoluteUrlProvider,
                mockUpdateEmailService,
                mockLettingAgentRemovedEmailService,
                mockCurrentUserService,
                mockLetterNotificationService,
            )
    }

    private val stubLetter =
        object : LetterTemplateModel {
            override val template = LetterTemplate.FREEHOLDERS_UPDATED_LETTER

            override fun toHashMap() = hashMapOf<String, String>()
        }

    private val capturedLetterDetails = mutableListOf<PropertyUpdateLetterDetails>()

    private val buildAdsLetter: (PropertyUpdateLetterDetails) -> LetterTemplateModel = { details ->
        capturedLetterDetails.add(details)
        stubLetter
    }

    private fun letterAddressFor(
        name: String,
        landlord: Landlord,
    ) = LetterAddressDataModel.fromNameAndAddress(name, AddressDataModel.fromAddress(landlord.address))

    @Test
    fun `sendUpdateEmails sends a letter instead of an email to an acting landlord with no email when given a letter builder`() {
        val actor = MockLandlordData.createIndividualLandlord(name = "Kim Chi", email = null)
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(ownership.registrationNumber).toString()
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Kim Chi", email = null))

        notifier.sendUpdateEmails(propertyId, bullets, buildAdsLetter)

        verify(mockLetterNotificationService).sendLetter(letterAddressFor("Kim Chi", actor), stubLetter)
        verify(mockUpdateEmailService, never()).sendEmail(any(), any())
        assertEquals(
            PropertyUpdateLetterDetails(
                recipientName = "Kim Chi",
                updater = PropertyUpdater.YOU,
                propertyAddress = ownership.address.toMultiLineAddress(),
                prn = expectedPrn,
            ),
            capturedLetterDetails.single(),
        )
    }

    @Test
    fun `sendUpdateEmails sends a letter instead of an email to a joint landlord with no email when given a letter builder`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val adsLandlord = MockLandlordData.createIndividualLandlord(name = "Ads Landlord", email = null)
        val emailLandlord = MockLandlordData.createIndividualLandlord(name = "Email Landlord", email = "other@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(
                id = propertyId,
                landlords = mutableSetOf(actor, adsLandlord, emailLandlord),
            )
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "actor@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets, buildAdsLetter)

        verify(mockLetterNotificationService).sendLetter(letterAddressFor("Ads Landlord", adsLandlord), stubLetter)
        verify(mockUpdateEmailService).sendEmail(eq("actor@example.com"), any())
        verify(mockUpdateEmailService).sendEmailToLandlord(eq(emailLandlord), any())
        verify(mockUpdateEmailService, never()).sendEmailToLandlord(eq(adsLandlord), any())
        assertEquals(PropertyUpdater.JOINT_LANDLORD, capturedLetterDetails.single().updater)
        assertEquals("Ads Landlord", capturedLetterDetails.single().recipientName)
    }

    @Test
    fun `sendUpdateEmails still notifies other landlords when sending a letter fails`() {
        val actor = MockLandlordData.createIndividualLandlord(name = "Kim Chi", email = null)
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Kim Chi", email = null))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
        doThrow(PersistentLetterSendException("Letter failed"))
            .whenever(mockLetterNotificationService)
            .sendLetter(any(), any())

        notifier.sendUpdateEmails(propertyId, bullets, buildAdsLetter)

        verify(mockUpdateEmailService).sendEmailToLandlord(eq(other), any())
    }

    @Test
    fun `sendUpdateEmails sends the update email to the current user as You`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmail(
            eq("current-user@example.com"),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == "Current User" && this.updater == PropertyUpdater.YOU &&
                    this.updatedBullets == bullets && this.propertyRecordUrl == "http://property" &&
                    this.prn == expectedPrn
            },
        )
    }

    // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
    @Test
    fun `sendUpdateEmails sends confirmation to the ADS user sentinel and notifies other landlords when the current user has no email`() {
        val actor = MockLandlordData.createIndividualLandlord(email = null)
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = null))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmail(eq(ADS_USER_SENTINEL_EMAIL_ADDRESS), any())
        verify(mockUpdateEmailService).sendEmailToLandlord(eq(other), any())
    }

    @Test
    fun `sendUpdateEmails notifies every other landlord but not the acting landlord`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmailToLandlord(
            eq(other),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == other.name && this.updater == PropertyUpdater.JOINT_LANDLORD &&
                    this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService, never()).sendEmailToLandlord(eq(actor), any())
    }

    @Test
    fun `sendUpdateEmails sends no notification when there are no other landlords`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateEmails notifies all landlords when a letting agent makes the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(true)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmailToLandlord(
            eq(landlordOne),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == landlordOne.name && this.updater == PropertyUpdater.LETTING_AGENT &&
                    this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService).sendEmailToLandlord(eq(landlordTwo), any())
        verify(mockUpdateEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails throws when there is no acting landlord and the current user is not authorised to edit`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

        verify(mockUpdateEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate notifies all landlords when a letting agent makes the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(true)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmailToLandlord(
            eq(landlordOne),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == landlordOne.name && this.updater == PropertyUpdater.LETTING_AGENT &&
                    this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService).sendEmailToLandlord(eq(landlordTwo), any())
        verify(mockUpdateEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate sends no emails when a landlord makes the update`() {
        val actingLandlord = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockUpdateEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate throws when no acting landlord and current user is not authorised`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets) }

        verify(mockUpdateEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateWithLettingAgentRemovedEmails sends confirmation to the current user`() {
        val baseUserId = "acting-user"
        val lettingAgentEmail = "agent@example.com"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateWithLettingAgentRemovedEmails(propertyId, updatedMessage, lettingAgentEmail)

        verify(mockLettingAgentRemovedEmailService).sendEmail(
            eq("current-user@example.com"),
            argThat<PropertyUpdateWithLettingAgentRemovedConfirmation> {
                this.recipientName == "Current User" && this.updater == PropertyUpdater.YOU &&
                    this.lettingAgentEmail == lettingAgentEmail && this.updatedBullets == listOf(updatedMessage)
            },
        )
        verify(mockLettingAgentRemovedEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateWithLettingAgentRemovedEmails notifies other landlords through sendEmailToLandlord`() {
        val baseUserId = "acting-user"
        val lettingAgentEmail = "agent@example.com"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateWithLettingAgentRemovedEmails(propertyId, updatedMessage, lettingAgentEmail)

        verify(mockLettingAgentRemovedEmailService).sendEmailToLandlord(
            eq(other),
            argThat<PropertyUpdateWithLettingAgentRemovedConfirmation> {
                this.recipientName == other.name && this.updater == PropertyUpdater.JOINT_LANDLORD &&
                    this.lettingAgentEmail == lettingAgentEmail
            },
        )
        verify(mockLettingAgentRemovedEmailService, never()).sendEmailToLandlord(eq(actor), any())
    }
}
