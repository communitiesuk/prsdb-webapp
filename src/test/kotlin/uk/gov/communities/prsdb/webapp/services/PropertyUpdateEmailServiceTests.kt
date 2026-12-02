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
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordPropertyUpdateNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordPropertyUpdateWithLettingAgentRemovedNotification
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LettingAgentPropertyUpdateNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmation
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
    private lateinit var mockConfirmationEmailService: EmailNotificationService<PropertyUpdateConfirmation>

    @Mock
    private lateinit var mockNotificationEmailService: EmailNotificationService<JointLandlordPropertyUpdateNotificationEmail>

    @Mock
    private lateinit var mockLettingAgentRemovedEmailService:
        EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>

    @Mock
    private lateinit var mockJointLandlordLettingAgentRemovedEmailService:
        EmailNotificationService<JointLandlordPropertyUpdateWithLettingAgentRemovedNotification>

    @Mock
    private lateinit var mockLettingAgentUpdateEmailService:
        EmailNotificationService<LettingAgentPropertyUpdateNotificationEmail>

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
                mockConfirmationEmailService,
                mockNotificationEmailService,
                mockLettingAgentRemovedEmailService,
                mockJointLandlordLettingAgentRemovedEmailService,
                mockLettingAgentUpdateEmailService,
                mockCurrentUserService,
            )
    }

    @Test
    fun `sendUpdateEmails sends the confirmation to the current user with the given bullets`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getCurrentEmail()).thenReturn("current-user@example.com")
        whenever(mockAbsoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("http://dashboard"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockConfirmationEmailService).sendEmail(
            eq("current-user@example.com"),
            argThat<PropertyUpdateConfirmation> { this.updatedBullets == bullets },
        )
    }

    // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
    @Test
    fun `sendUpdateEmails notifies other landlords when the current user has no email`() {
        val actor = MockLandlordData.createIndividualLandlord(email = null)
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Current User", null))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockNotificationEmailService).sendEmailToLandlord(eq(other), any())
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
        whenever(mockCurrentUserService.getCurrentEmail()).thenReturn("current-user@example.com")
        whenever(mockAbsoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("http://dashboard"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockNotificationEmailService).sendEmailToLandlord(
            eq(other),
            argThat<JointLandlordPropertyUpdateNotificationEmail> {
                this.recipientName == other.name && this.updatedBullets == bullets &&
                    this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockNotificationEmailService, never()).sendEmailToLandlord(eq(actor), any())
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
        whenever(mockCurrentUserService.getCurrentEmail()).thenReturn("current-user@example.com")
        whenever(mockAbsoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("http://dashboard"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockNotificationEmailService, never()).sendEmailToLandlord(any(), any())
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

        verify(mockLettingAgentUpdateEmailService).sendEmailToLandlord(
            eq(landlordOne),
            argThat<LettingAgentPropertyUpdateNotificationEmail> {
                this.recipientName == landlordOne.name && this.updatedBullets == bullets &&
                    this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockLettingAgentUpdateEmailService).sendEmailToLandlord(eq(landlordTwo), any())
        verify(mockConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockNotificationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendUpdateEmails throws when there is no acting landlord and the current user is not authorised to edit`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

        verify(mockConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockNotificationEmailService, never()).sendEmail(any(), any())
        verify(mockLettingAgentUpdateEmailService, never()).sendEmail(any(), any())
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

        verify(mockLettingAgentUpdateEmailService).sendEmailToLandlord(
            eq(landlordOne),
            argThat<LettingAgentPropertyUpdateNotificationEmail> {
                this.recipientName == landlordOne.name && this.updatedBullets == bullets &&
                    this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockLettingAgentUpdateEmailService).sendEmailToLandlord(eq(landlordTwo), any())
        verify(mockConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockNotificationEmailService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate sends no emails when a landlord makes the update`() {
        val actingLandlord = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verify(mockLettingAgentUpdateEmailService, never()).sendEmail(any(), any())
        verify(mockConfirmationEmailService, never()).sendEmail(any(), any())
        verify(mockNotificationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate throws when no acting landlord and current user is not authorised`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets) }

        verify(mockLettingAgentUpdateEmailService, never()).sendEmail(any(), any())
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
}
