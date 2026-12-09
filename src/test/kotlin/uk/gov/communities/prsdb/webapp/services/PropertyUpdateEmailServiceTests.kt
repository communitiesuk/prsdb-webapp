package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordPropertyUpdateWithLettingAgentRemovedNotification
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail.Companion.JOINT_LANDLORD
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail.Companion.LETTING_AGENT
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail.Companion.YOU
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmation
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
    private lateinit var mockUpdateNotificationEmailService: EmailNotificationService<PropertyUpdateNotificationEmail>

    @Mock
    private lateinit var mockLettingAgentRemovedEmailService:
        EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>

    @Mock
    private lateinit var mockJointLandlordLettingAgentRemovedEmailService:
        EmailNotificationService<JointLandlordPropertyUpdateWithLettingAgentRemovedNotification>

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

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
                mockUpdateNotificationEmailService,
                mockLettingAgentRemovedEmailService,
                mockJointLandlordLettingAgentRemovedEmailService,
                mockCurrentUserService,
            )
    }

    @Test
    fun `sendUpdateEmails tells the updater they made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService)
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

        verify(mockUpdateNotificationEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateNotificationEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedEmail(ownership, "Lois", JOINT_LANDLORD)))
    }

    @Test
    fun `sendUpdateEmails tells every other landlord that a joint landlord made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedEmail(ownership, "Lois", JOINT_LANDLORD)))
        verify(mockUpdateNotificationEmailService, never()).sendEmailToLandlord(eq(actor), any())
        verify(mockUpdateNotificationEmailService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `sendUpdateEmails tells an org joint landlord that a joint landlord made the update`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, orgLandlord))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService)
            .sendEmailToLandlord(eq(orgLandlord), eq(expectedEmail(ownership, "Acme Lettings", JOINT_LANDLORD)))
    }

    @Test
    fun `sendUpdateEmails sends no joint landlord notification when there are no other landlords`() {
        val actor = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        arrangeLandlordUpdate(actor, ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells the org's other admins who made the update when an org member makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLandlordUpdate(orgLandlord, ownership, RegisteredUserDetails(name = "Ann Admin", email = "ann@example.com"))
        whenever(mockUpdateNotificationEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com", "bob@example.com"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService)
            .sendEmail(eq("ann@example.com"), eq(expectedEmail(ownership, "Ann Admin", YOU)))
        verify(mockUpdateNotificationEmailService)
            .sendEmail(eq("bob@example.com"), eq(expectedEmail(ownership, "Acme Lettings", "Ann Admin")))
        verify(mockUpdateNotificationEmailService, times(2)).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells all the org's admins who made the update when an org editor makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLandlordUpdate(orgLandlord, ownership, RegisteredUserDetails(name = "Ed Editor", email = "ed@example.com"))
        whenever(mockUpdateNotificationEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com", "bob@example.com"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService)
            .sendEmail(eq("ed@example.com"), eq(expectedEmail(ownership, "Ed Editor", YOU)))
        verify(mockUpdateNotificationEmailService)
            .sendEmail(eq("ann@example.com"), eq(expectedEmail(ownership, "Acme Lettings", "Ed Editor")))
        verify(mockUpdateNotificationEmailService)
            .sendEmail(eq("bob@example.com"), eq(expectedEmail(ownership, "Acme Lettings", "Ed Editor")))
        verify(mockUpdateNotificationEmailService, times(3)).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells other landlords that a joint landlord made the update when an org member makes it`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord, other))
        arrangeLandlordUpdate(orgLandlord, ownership, RegisteredUserDetails(name = "Ann Admin", email = "ann@example.com"))
        whenever(mockUpdateNotificationEmailService.getLandlordRecipientAddresses(orgLandlord))
            .thenReturn(listOf("ann@example.com"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService)
            .sendEmailToLandlord(eq(other), eq(expectedEmail(ownership, "Lois", JOINT_LANDLORD)))
        verify(mockUpdateNotificationEmailService, never()).sendEmailToLandlord(eq(orgLandlord), any())
    }

    @Test
    fun `sendUpdateEmails tells all landlords their letting agent made the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        arrangeLettingAgentUpdate(ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService).sendEmailToLandlord(
            eq(landlordOne),
            eq(expectedEmail(ownership, "James", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateNotificationEmailService).sendEmailToLandlord(
            eq(landlordTwo),
            eq(expectedEmail(ownership, "Lois", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateNotificationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendUpdateEmails tells an org landlord their letting agent made the update`() {
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(orgLandlord))
        arrangeLettingAgentUpdate(ownership)

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateNotificationEmailService).sendEmailToLandlord(
            eq(orgLandlord),
            eq(expectedEmail(ownership, "Acme Lettings", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateNotificationEmailService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `sendUpdateEmails throws when there is no acting landlord and the current user is not authorised to edit`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

        verify(mockUpdateNotificationEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateNotificationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate tells all landlords their letting agent made the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val ownership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        arrangeLettingAgentUpdate(ownership)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockUpdateNotificationEmailService).sendEmailToLandlord(
            eq(landlordOne),
            eq(expectedEmail(ownership, "James", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateNotificationEmailService).sendEmailToLandlord(
            eq(landlordTwo),
            eq(expectedEmail(ownership, "Lois", LETTING_AGENT, updaterIsLettingAgent = true)),
        )
        verify(mockUpdateNotificationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate sends no emails when a landlord makes the update`() {
        val actingLandlord = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockUpdateNotificationEmailService, never()).sendEmail(any(), any())
        verify(mockUpdateNotificationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate throws when no acting landlord and current user is not authorised`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets) }

        verify(mockUpdateNotificationEmailService, never()).sendEmailToLandlord(any(), any())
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
                this.name == "Current User" && this.lettingAgentEmail == lettingAgentEmail &&
                    this.updatedMessage == updatedMessage
            },
        )
        verify(mockJointLandlordLettingAgentRemovedEmailService, never()).sendEmailToLandlord(any(), any())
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

        verify(mockJointLandlordLettingAgentRemovedEmailService).sendEmailToLandlord(
            eq(other),
            argThat<JointLandlordPropertyUpdateWithLettingAgentRemovedNotification> {
                this.recipientName == other.name && this.lettingAgentEmail == lettingAgentEmail
            },
        )
        verify(mockJointLandlordLettingAgentRemovedEmailService, never()).sendEmailToLandlord(eq(actor), any())
    }

    private fun expectedEmail(
        ownership: PropertyOwnership,
        recipientName: String,
        updater: String,
        updaterIsLettingAgent: Boolean = false,
    ) = PropertyUpdateNotificationEmail(
        recipientName = recipientName,
        singleLineAddress = ownership.address.singleLineAddress,
        propertyAddress = ownership.address.toMultiLineAddress(),
        prn = RegistrationNumberDataModel.fromRegistrationNumber(ownership.registrationNumber).toString(),
        updater = updater,
        updatedBullets = bullets,
        propertyRecordUrl = "http://property",
        updaterIsLettingAgent = updaterIsLettingAgent,
    )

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
