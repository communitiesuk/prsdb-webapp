package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.exceptions.TransientLetterSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.CancelDelegationJointLandlordNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.CancelDelegationLandlordConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.CancelDelegationLettingAgentNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.DelegateToLettingAgentConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.DelegateToLettingAgentInvitationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.DelegateToLettingAgentInvitationWithDeadlineEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordDelegateToLettingAgentNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.CancelDelegationLandlordConfirmationLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.DelegateToLettingAgentConfirmationLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.net.URI
import java.util.UUID
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class DelegateToLettingAgentEmailServiceTests {
    @Mock
    private lateinit var mockPropertyOwnershipService: PropertyOwnershipService

    @Mock
    private lateinit var mockUserToLandlordService: UserToLandlordService

    @Mock
    private lateinit var mockAbsoluteUrlProvider: AbsoluteUrlProvider

    @Mock
    private lateinit var mockEmailNotificationService: EmailNotificationService<EmailTemplateModel>

    @Mock
    private lateinit var mockCancelLettingAgentNotificationEmailService:
        EmailNotificationService<CancelDelegationLettingAgentNotificationEmail>

    @Mock
    private lateinit var mockInvitationEmailService: EmailNotificationService<DelegateToLettingAgentInvitationEmail>

    @Mock
    private lateinit var mockInvitationWithDeadlineEmailService:
        EmailNotificationService<DelegateToLettingAgentInvitationWithDeadlineEmail>

    @Mock
    private lateinit var mockLetterNotificationService: LetterNotificationService<LetterTemplateModel>

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    private val propertyOwnershipId = 123L
    private val agentEmail = "agent@example.com"

    private lateinit var emailService: DelegateToLettingAgentEmailService

    @BeforeEach
    fun setUp() {
        emailService =
            DelegateToLettingAgentEmailService(
                mockPropertyOwnershipService,
                mockUserToLandlordService,
                mockAbsoluteUrlProvider,
                mockCancelLettingAgentNotificationEmailService,
                mockInvitationEmailService,
                mockInvitationWithDeadlineEmailService,
                EmailOrLetterNotificationService(mockEmailNotificationService, mockLetterNotificationService),
                mockCurrentUserService,
            )
    }

    @Test
    fun `sendDelegationEmails sends confirmation email to the current user`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyOwnershipId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyOwnershipId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId)).thenReturn(URI("http://property"))

        emailService.sendDelegationEmailOrLetterToLandlords(propertyOwnershipId, agentEmail)

        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        verify(mockEmailNotificationService).sendEmail(
            eq("current-user@example.com"),
            argThat<EmailTemplateModel> {
                this is DelegateToLettingAgentConfirmationEmail &&
                    this.recipientName == "Current User" && this.lettingAgentEmail == agentEmail && this.prn == expectedPrn
            },
        )
    }

    @Test
    fun `sendDelegationEmails sends a confirmation letter instead of an email when the current user has no email`() {
        val actor = MockLandlordData.createIndividualLandlord(email = null)
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyOwnershipId, landlords = mutableSetOf(actor, other))
        val currentUserAddress = AddressDataModel.fromAddress(actor.address)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyOwnershipId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails("Current User", null, currentUserAddress))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId)).thenReturn(URI("http://property"))

        emailService.sendDelegationEmailOrLetterToLandlords(propertyOwnershipId, agentEmail)

        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        verify(mockLetterNotificationService).sendLetter(
            LetterAddressDataModel.fromNameAndAddress("Current User", currentUserAddress),
            DelegateToLettingAgentConfirmationLetter(
                recipientName = "Current User",
                updater = PropertyUpdater.YOU,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = expectedPrn,
                lettingAgentEmail = agentEmail,
            ),
        )
        verify(mockEmailNotificationService, never()).sendEmail(any(), any())
        verify(mockEmailNotificationService).sendEmailToLandlord(
            eq(other),
            argThat<EmailTemplateModel> {
                this is JointLandlordDelegateToLettingAgentNotificationEmail &&
                    recipientName == other.name && lettingAgentEmail == agentEmail && propertyRecordUrl == "http://property"
            },
        )
        verify(mockEmailNotificationService, never()).sendEmailToLandlord(eq(actor), any())
    }

    @Test
    fun `sendDelegationEmails sends a letter instead of an email to a joint landlord with no email`() {
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser("acting-user"),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = null)
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyOwnershipId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyOwnershipId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId)).thenReturn(URI("http://property"))

        emailService.sendDelegationEmailOrLetterToLandlords(propertyOwnershipId, agentEmail)

        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        verify(mockLetterNotificationService).sendLetter(
            LetterAddressDataModel.fromNameAndAddress("Lois", AddressDataModel.fromAddress(other.address)),
            DelegateToLettingAgentConfirmationLetter(
                recipientName = "Lois",
                updater = PropertyUpdater.JOINT_LANDLORD,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = expectedPrn,
                lettingAgentEmail = agentEmail,
            ),
        )
        verify(mockEmailNotificationService, never()).sendEmailToLandlord(any(), any())
        verify(mockEmailNotificationService).sendEmail(eq("current-user@example.com"), any())
    }

    @Test
    fun `sendDelegationEmails logs letter failures and still notifies the other landlords`() {
        val actor = MockLandlordData.createIndividualLandlord(email = null)
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = null)
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyOwnershipId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyOwnershipId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails("Current User", null, AddressDataModel.fromAddress(actor.address)))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId)).thenReturn(URI("http://property"))
        whenever(mockLetterNotificationService.sendLetter(any(), any()))
            .thenThrow(TransientLetterSendException("Notify is down"))

        emailService.sendDelegationEmailOrLetterToLandlords(propertyOwnershipId, agentEmail)

        verify(mockLetterNotificationService).sendLetter(
            any(),
            argThat<LetterTemplateModel> { this is DelegateToLettingAgentConfirmationLetter && recipientName == "Current User" },
        )
        verify(mockLetterNotificationService).sendLetter(
            any(),
            argThat<LetterTemplateModel> { this is DelegateToLettingAgentConfirmationLetter && recipientName == "Lois" },
        )
    }

    @Test
    fun `sendDelegationEmails sends notifications to joint landlords but not the acting landlord`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyOwnershipId, landlords = mutableSetOf(actor, other))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyOwnershipId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId)).thenReturn(URI("http://property"))

        emailService.sendDelegationEmailOrLetterToLandlords(propertyOwnershipId, agentEmail)

        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        verify(mockEmailNotificationService).sendEmailToLandlord(
            eq(other),
            argThat<EmailTemplateModel> {
                this is JointLandlordDelegateToLettingAgentNotificationEmail &&
                    this.recipientName == other.name && this.lettingAgentEmail == agentEmail &&
                    this.propertyRecordUrl == "http://property" && this.prn == expectedPrn
            },
        )
        verify(mockEmailNotificationService, never()).sendEmailToLandlord(eq(actor), any())
        verifyNoInteractions(mockLetterNotificationService)
    }

    @Test
    fun `sendDelegationEmails does not send notification when no joint landlords`() {
        val baseUserId = "acting-user"
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser(baseUserId),
                email = "actor@example.com",
            )
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyOwnershipId, landlords = mutableSetOf(actor))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyOwnershipId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId)).thenReturn(URI("http://property"))

        emailService.sendDelegationEmailOrLetterToLandlords(propertyOwnershipId, agentEmail)

        verify(mockEmailNotificationService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendDelegationEmailToLettingAgent sends no-deadline template when deadlineDate is null`() {
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = propertyOwnershipId)
        val token = UUID.randomUUID()
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(token))
            .thenReturn(URI("https://example.com/landlord/letting-agent/property-details/$token"))
        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()

        emailService.sendDelegationEmailToLettingAgent(propertyOwnership, agentEmail, invitationToken = token)

        verify(mockInvitationEmailService).sendEmail(
            eq(agentEmail),
            argThat<DelegateToLettingAgentInvitationEmail> {
                this.registrationNumber == expectedPrn &&
                    this.invitationLink == "https://example.com/landlord/letting-agent/property-details/$token"
            },
        )
        verify(mockInvitationWithDeadlineEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendDelegationEmailToLettingAgent sends with-deadline template when deadlineDate is provided`() {
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = propertyOwnershipId)
        val token = UUID.randomUUID()
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(token))
            .thenReturn(URI("https://example.com/landlord/letting-agent/property-details/$token"))
        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()

        emailService.sendDelegationEmailToLettingAgent(
            propertyOwnership,
            agentEmail,
            "13 June 2026",
            invitationToken = token,
        )

        verify(mockInvitationWithDeadlineEmailService).sendEmail(
            eq(agentEmail),
            argThat<DelegateToLettingAgentInvitationWithDeadlineEmail> {
                this.registrationNumber == expectedPrn && this.deadlineDate == "13 June 2026" &&
                    this.invitationLink == "https://example.com/landlord/letting-agent/property-details/$token"
            },
        )
        verify(mockInvitationEmailService, never()).sendEmail(any(), any())
    }

    @Test
    fun `sendCancellationEmails sends a confirmation letter instead of an email when the current user has no email`() {
        val actor = MockLandlordData.createIndividualLandlord(name = "Alice", email = null)
        val other = MockLandlordData.createIndividualLandlord(name = "Bob", email = "bob@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(actor, other))
        val currentUserAddress = AddressDataModel.fromAddress(actor.address)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails("Current User", null, currentUserAddress))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        verify(mockLetterNotificationService).sendLetter(
            LetterAddressDataModel.fromNameAndAddress("Current User", currentUserAddress),
            CancelDelegationLandlordConfirmationLetter(
                recipientName = "Current User",
                updater = PropertyUpdater.YOU,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                lettingAgentEmail = agentEmail,
            ),
        )
        verify(mockEmailNotificationService, never()).sendEmail(any(), any())
        verify(mockEmailNotificationService).sendEmailToLandlord(
            eq(other),
            argThat<EmailTemplateModel> {
                this is CancelDelegationJointLandlordNotificationEmail &&
                    jointLandlordName == other.name && lettingAgentEmail == agentEmail &&
                    propertyRecordUrl == "https://example.com/property/5"
            },
        )
        verify(mockEmailNotificationService, never()).sendEmailToLandlord(eq(actor), any())
        verify(mockCancelLettingAgentNotificationEmailService).sendEmail(
            eq(agentEmail),
            argThat<CancelDelegationLettingAgentNotificationEmail> {
                propertyAddress == propertyOwnership.address.toMultiLineAddress()
            },
        )
    }

    @Test
    fun `sendCancellationEmails sends a letter instead of an email to a joint landlord with no email`() {
        val actor = MockLandlordData.createIndividualLandlord(name = "Alice", email = "alice@example.com")
        val other = MockLandlordData.createIndividualLandlord(name = "Bob", email = null)
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(actor, other))
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        verify(mockLetterNotificationService).sendLetter(
            LetterAddressDataModel.fromNameAndAddress("Bob", AddressDataModel.fromAddress(other.address)),
            CancelDelegationLandlordConfirmationLetter(
                recipientName = "Bob",
                updater = PropertyUpdater.JOINT_LANDLORD,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                lettingAgentEmail = agentEmail,
            ),
        )
        verify(mockEmailNotificationService, never()).sendEmailToLandlord(any(), any())
        verify(mockEmailNotificationService).sendEmail(
            eq("current-user@example.com"),
            argThat<EmailTemplateModel> { this is CancelDelegationLandlordConfirmationEmail },
        )
    }

    @Test
    fun `sendCancellationEmails logs letter failures and still notifies the others`() {
        val actor = MockLandlordData.createIndividualLandlord(name = "Alice", email = null)
        val other = MockLandlordData.createIndividualLandlord(name = "Bob", email = null)
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(actor, other))
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails("Current User", null, AddressDataModel.fromAddress(actor.address)))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))
        whenever(mockLetterNotificationService.sendLetter(any(), any()))
            .thenThrow(TransientLetterSendException("Notify is down"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        verify(mockLetterNotificationService).sendLetter(
            any(),
            argThat<LetterTemplateModel> { this is CancelDelegationLandlordConfirmationLetter && recipientName == "Current User" },
        )
        verify(mockLetterNotificationService).sendLetter(
            any(),
            argThat<LetterTemplateModel> { this is CancelDelegationLandlordConfirmationLetter && recipientName == "Bob" },
        )
        verify(mockCancelLettingAgentNotificationEmailService).sendEmail(eq(agentEmail), any())
    }

    @Test
    fun `sendCancellationEmails sends confirmation email to the current user with correct details`() {
        val landlord = MockLandlordData.createIndividualLandlord(name = "Alice", email = "alice@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(landlord))
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        verify(mockEmailNotificationService).sendEmail(
            eq("current-user@example.com"),
            argThat<EmailTemplateModel> {
                this is CancelDelegationLandlordConfirmationEmail &&
                    landlordName == "Current User" && lettingAgentEmail == agentEmail &&
                    propertyAddress == propertyOwnership.address.toMultiLineAddress() &&
                    propertyRecordUrl == "https://example.com/property/5" && prn == expectedPrn
            },
        )
        verifyNoInteractions(mockLetterNotificationService)
    }

    @Test
    fun `sendCancellationEmails notifies joint landlords through sendEmailToLandlord`() {
        val actingLandlord = MockLandlordData.createIndividualLandlord(name = "Alice", email = "alice@example.com")
        val jointLandlord = MockLandlordData.createIndividualLandlord(name = "Bob", email = "bob@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(
                id = 5,
                landlords = mutableSetOf(actingLandlord, jointLandlord),
            )
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(actingLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        verify(mockEmailNotificationService).sendEmailToLandlord(
            eq(jointLandlord),
            argThat<EmailTemplateModel> {
                this is CancelDelegationJointLandlordNotificationEmail &&
                    jointLandlordName == "Bob" && lettingAgentEmail == agentEmail && prn == expectedPrn
            },
        )
        verify(mockEmailNotificationService, never()).sendEmailToLandlord(eq(actingLandlord), any())
        verifyNoInteractions(mockLetterNotificationService)
    }

    @Test
    fun `sendCancellationEmails sends notification to letting agent`() {
        val landlord = MockLandlordData.createIndividualLandlord(name = "Alice", email = "alice@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(landlord))
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        val captor = argumentCaptor<CancelDelegationLettingAgentNotificationEmail>()
        verify(mockCancelLettingAgentNotificationEmailService).sendEmail(eq(agentEmail), captor.capture())
        assertEquals(propertyOwnership.address.toMultiLineAddress(), captor.firstValue.propertyAddress)
        assertEquals(propertyOwnership.address.singleLineAddress, captor.firstValue.singleLineAddress)
    }

    @Test
    fun `sendCancellationEmails does not send joint landlord email when there are no other landlords`() {
        val landlord = MockLandlordData.createIndividualLandlord(name = "Alice", email = "alice@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(landlord))
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Current User", email = "current-user@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(5)).thenReturn(URI("https://example.com/property/5"))

        emailService.sendCancellationEmails(propertyOwnership, agentEmail)

        verify(mockEmailNotificationService, never()).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendLettingAgentCancellationEmail sends only the letting agent notification email`() {
        val landlord = MockLandlordData.createIndividualLandlord(name = "Alice", email = "alice@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = 5, landlords = mutableSetOf(landlord))

        emailService.sendLettingAgentCancellationEmail(propertyOwnership, agentEmail)

        val captor = argumentCaptor<CancelDelegationLettingAgentNotificationEmail>()
        verify(mockCancelLettingAgentNotificationEmailService).sendEmail(eq(agentEmail), captor.capture())
        assertEquals(propertyOwnership.address.toMultiLineAddress(), captor.firstValue.propertyAddress)
        assertEquals(propertyOwnership.address.singleLineAddress, captor.firstValue.singleLineAddress)
        verifyNoInteractions(mockEmailNotificationService, mockLetterNotificationService)
    }
}
