package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail.Companion.JOINT_LANDLORD
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail.Companion.LETTING_AGENT
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail.Companion.YOU
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmationEmail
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
    private lateinit var mockUpdateConfirmationEmailService: EmailNotificationService<PropertyUpdateConfirmationEmail>

    @Mock
    private lateinit var mockLettingAgentRemovedEmailService:
        EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmationEmail>

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    private val propertyId = 123L
    private val bullets = listOf("The ownership type")
    private val updatedMessage = "The property was made unoccupied"
    private val lettingAgentEmail = "agent@example.com"

    private lateinit var notifier: PropertyUpdateEmailService

    @BeforeEach
    fun setUp() {
        notifier =
            PropertyUpdateEmailService(
                mockPropertyOwnershipService,
                mockUserToLandlordService,
                mockAbsoluteUrlProvider,
                mockUpdateConfirmationEmailService,
                mockLettingAgentRemovedEmailService,
                mockCurrentUserService,
            )
    }

    @Test
    fun `sendUpdateEmails tells the updater they made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService)
            .sendEmail(eq("current-user@example.com"), eq(expectedEmail(ownership, "Current User", YOU)))
    }

    // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
    @Test
    fun `sendUpdateEmails notifies other landlords when the updater has no email`() {
        val actor = MockLandlordData.createIndividualLandlord(email = null)
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        arrangeLandlordUpdate(actor, ownership, RegisteredUserDetails(name = "Current User", email = null))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateConfirmationEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedEmail(ownership, "Lois", JOINT_LANDLORD)))
    }

    @Test
    fun `sendUpdateEmails tells every other landlord that a joint landlord made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedEmail(ownership, "Lois", JOINT_LANDLORD)))
        verify(mockUpdateConfirmationEmailService, never()).sendEmailToLandlord(eq(actor), any())
        verify(mockUpdateConfirmationEmailService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `sendUpdateEmails tells an org joint landlord that a joint landlord made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, orgLandlord))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService)
            .sendEmailToLandlord(eq(orgLandlord), eq(expectedEmail(ownership, "Acme Lettings", JOINT_LANDLORD)))
    }

    @Test
    fun `sendUpdateEmails sends no joint landlord notification when there are no other landlords`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells the org's other admins who made the update when an org member makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLandlordUpdate(orgLandlord, ownership, RegisteredUserDetails(name = "Ann Admin", email = "ann@example.com"))
        whenever(mockUpdateConfirmationEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com", "bob@example.com"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService)
            .sendEmail(eq("ann@example.com"), eq(expectedEmail(ownership, "Ann Admin", YOU)))
        verify(mockUpdateConfirmationEmailService)
            .sendEmail(eq("bob@example.com"), eq(expectedEmail(ownership, "Acme Lettings", "Ann Admin")))
        verify(mockUpdateConfirmationEmailService, times(2)).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells all the org's admins who made the update when an org editor makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLandlordUpdate(orgLandlord, ownership, RegisteredUserDetails(name = "Ed Editor", email = "ed@example.com"))
        whenever(mockUpdateConfirmationEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com", "bob@example.com"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService)
            .sendEmail(eq("ed@example.com"), eq(expectedEmail(ownership, "Ed Editor", YOU)))
        verify(mockUpdateConfirmationEmailService)
            .sendEmail(eq("ann@example.com"), eq(expectedEmail(ownership, "Acme Lettings", "Ed Editor")))
        verify(mockUpdateConfirmationEmailService)
            .sendEmail(eq("bob@example.com"), eq(expectedEmail(ownership, "Acme Lettings", "Ed Editor")))
        verify(mockUpdateConfirmationEmailService, times(3)).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells other landlords that a joint landlord made the update when an org member makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord, other))
        arrangeLandlordUpdate(orgLandlord, ownership, RegisteredUserDetails(name = "Ann Admin", email = "ann@example.com"))
        whenever(mockUpdateConfirmationEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedEmail(ownership, "Lois", JOINT_LANDLORD)))
        verify(mockUpdateConfirmationEmailService, never()).sendEmailToLandlord(eq(orgLandlord), any())
    }

    @Test
    fun `sendUpdateEmails tells all landlords their letting agent made the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        arrangeLettingAgentUpdate(ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService).sendEmailToLandlord(
            eq(landlordOne),
            eq(expectedEmail(ownership, "James", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateConfirmationEmailService).sendEmailToLandlord(
            eq(landlordTwo),
            eq(expectedEmail(ownership, "Lois", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateConfirmationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells an org landlord their letting agent made the update`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLettingAgentUpdate(ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService).sendEmailToLandlord(
            eq(orgLandlord),
            eq(expectedEmail(ownership, "Acme Lettings", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateConfirmationEmailService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `sendUpdateEmails throws when there is no acting landlord and the current user is not authorised to edit`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

        verify(mockUpdateConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateConfirmationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate tells all landlords their letting agent made the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        arrangeLettingAgentUpdate(ownership)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService).sendEmailToLandlord(
            eq(landlordOne),
            eq(expectedEmail(ownership, "James", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateConfirmationEmailService).sendEmailToLandlord(
            eq(landlordTwo),
            eq(expectedEmail(ownership, "Lois", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateConfirmationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate sends no emails when a landlord makes the update`() {
        val actingLandlord = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockUpdateConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateConfirmationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate throws when no acting landlord and current user is not authorised`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets) }

        verify(mockUpdateConfirmationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateWithLettingAgentRemovedEmails tells the updater they made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        arrangeLettingAgentRemovedUpdate(actor, ownership)

        notifier.sendUpdateWithLettingAgentRemovedEmails(propertyId, updatedMessage, lettingAgentEmail)

        verify(mockLettingAgentRemovedEmailService)
            .sendEmail(eq("current-user@example.com"), eq(expectedLettingAgentRemovedEmail(ownership, "Current User", YOU)))
        verify(mockLettingAgentRemovedEmailService, never()).sendEmailToLandlord(any(), any())
        verify(mockUpdateConfirmationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateWithLettingAgentRemovedEmails tells every other landlord that a joint landlord made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        arrangeLettingAgentRemovedUpdate(actor, ownership)

        notifier.sendUpdateWithLettingAgentRemovedEmails(propertyId, updatedMessage, lettingAgentEmail)

        verify(mockLettingAgentRemovedEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedLettingAgentRemovedEmail(ownership, "Lois", JOINT_LANDLORD)))
        verify(mockLettingAgentRemovedEmailService, never()).sendEmailToLandlord(eq(actor), any())
    }

    @Test
    fun `sendUpdateWithLettingAgentRemovedEmails tells the org's other admins who made the update when an org member makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLettingAgentRemovedUpdate(
            orgLandlord,
            ownership,
            RegisteredUserDetails(name = "Ann Admin", email = "ann@example.com"),
        )
        whenever(mockLettingAgentRemovedEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com", "bob@example.com"))

        notifier.sendUpdateWithLettingAgentRemovedEmails(propertyId, updatedMessage, lettingAgentEmail)

        verify(mockLettingAgentRemovedEmailService)
            .sendEmail(eq("ann@example.com"), eq(expectedLettingAgentRemovedEmail(ownership, "Ann Admin", YOU)))
        verify(mockLettingAgentRemovedEmailService)
            .sendEmail(eq("bob@example.com"), eq(expectedLettingAgentRemovedEmail(ownership, "Acme Lettings", "Ann Admin")))
        verify(mockLettingAgentRemovedEmailService, times(2)).sendEmail(any(), any())
    }

    private fun expectedEmail(
        ownership: PropertyOwnership,
        recipientName: String,
        updater: String,
        updaterIsLettingAgent: Boolean = false,
    ) = PropertyUpdateConfirmationEmail(
        recipientName = recipientName,
        singleLineAddress = ownership.address.singleLineAddress,
        propertyAddress = ownership.address.toMultiLineAddress(),
        prn = RegistrationNumberDataModel.fromRegistrationNumber(ownership.registrationNumber).toString(),
        updater = updater,
        updatedBullets = bullets,
        propertyRecordUrl = "http://property",
        updaterIsLettingAgent = updaterIsLettingAgent,
    )

    private fun expectedLettingAgentRemovedEmail(
        ownership: PropertyOwnership,
        recipientName: String,
        updater: String,
    ) = PropertyUpdateWithLettingAgentRemovedConfirmationEmail(
        recipientName = recipientName,
        singleLineAddress = ownership.address.singleLineAddress,
        propertyAddress = ownership.address.toMultiLineAddress(),
        prn = RegistrationNumberDataModel.fromRegistrationNumber(ownership.registrationNumber).toString(),
        updater = updater,
        updatedBullets = listOf(updatedMessage),
        lettingAgentEmail = lettingAgentEmail,
        propertyRecordUrl = "http://property",
    )

    private fun arrangeLettingAgentRemovedUpdate(
        actingLandlord: Landlord,
        ownership: PropertyOwnership,
        currentUser: RegisteredUserDetails = RegisteredUserDetails(name = "Current User", email = "current-user@example.com"),
    ) {
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actingLandlord)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(currentUser)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
    }

    private fun arrangeLandlordUpdate(
        actingLandlord: Landlord,
        ownership: PropertyOwnership,
        currentUser: RegisteredUserDetails = RegisteredUserDetails(name = "Current User", email = "current-user@example.com"),
    ) {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(currentUser)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
    }

    private fun arrangeLettingAgentUpdate(ownership: PropertyOwnership) {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(true)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
    }
}
