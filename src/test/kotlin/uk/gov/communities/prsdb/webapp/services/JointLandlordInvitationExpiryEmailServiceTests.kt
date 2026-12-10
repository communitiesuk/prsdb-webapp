package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.JOINT_LANDLORD_INVITATION_LIFETIME_IN_DAYS
import uk.gov.communities.prsdb.webapp.database.entity.JointLandlordInvitation
import uk.gov.communities.prsdb.webapp.database.repository.JointLandlordInvitationRepository
import uk.gov.communities.prsdb.webapp.exceptions.NotificationSendFailureReason
import uk.gov.communities.prsdb.webapp.exceptions.PersistentEmailSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationExpiryEmail
import uk.gov.communities.prsdb.webapp.testHelpers.DateTimeTestHelper.Companion.getInstantDaysAgoInUK
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockJointLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.net.URI
import java.time.Instant

class JointLandlordInvitationExpiryEmailServiceTests {
    private lateinit var mockJointLandlordInvitationRepository: JointLandlordInvitationRepository
    private lateinit var mockExpiryEmailNotificationService: EmailNotificationService<JointLandlordInvitationExpiryEmail>
    private lateinit var mockAbsoluteUrlProvider: AbsoluteUrlProvider
    private lateinit var mockSwapToIndividualNudgeEmailService: SwapToIndividualNudgeEmailService
    private lateinit var expiryService: JointLandlordInvitationExpiryEmailService

    private val expiredCreatedDate: Instant = getInstantDaysAgoInUK(JOINT_LANDLORD_INVITATION_LIFETIME_IN_DAYS + 1)

    @BeforeEach
    fun setup() {
        mockJointLandlordInvitationRepository = mock()
        mockExpiryEmailNotificationService = mock()
        mockAbsoluteUrlProvider = mock()
        mockSwapToIndividualNudgeEmailService = mock()
        expiryService =
            JointLandlordInvitationExpiryEmailService(
                mockJointLandlordInvitationRepository,
                mockExpiryEmailNotificationService,
                mockAbsoluteUrlProvider,
                mockSwapToIndividualNudgeEmailService,
            )
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations sends expiry email to the primary landlord for each expired invitation`() {
        val primaryLandlord = MockLandlordData.createIndividualLandlord(name = "Lois", email = "lois@example.com")
        val address = MockLandlordData.createAddress(singleLineAddress = "Flat 1, 11 Elm Drive, London, NW8 2DK")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(primaryLandlord), address = address)
        val invitation =
            MockJointLandlordData.createJointLandlordInvitation(
                email = "very-real-email@example.com",
                propertyOwnership = propertyOwnership,
                createdDate = expiredCreatedDate,
            )
        val propertyRecordUri = URI("https://example.com/landlord/property/1")

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(listOf(invitation))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(propertyRecordUri)

        expiryService.sendExpiryEmailsForExpiredInvitations()

        val emailModelCaptor = argumentCaptor<JointLandlordInvitationExpiryEmail>()
        verify(mockExpiryEmailNotificationService).sendEmailToLandlord(eq(primaryLandlord), emailModelCaptor.capture())

        val sentEmail = emailModelCaptor.firstValue
        assertEquals("Lois", sentEmail.recipientName)
        assertEquals("very-real-email@example.com", sentEmail.invitedEmail)
        assertEquals("Flat 1\n11 Elm Drive\nLondon\nNW8 2DK\nEngland", sentEmail.propertyAddress)
        assertEquals(propertyRecordUri, sentEmail.propertyRecordUri)
        assertEquals(28, sentEmail.expiryDays)
        assertEquals(
            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
            sentEmail.prn,
        )
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations sends one email per expired invitation`() {
        val invitations =
            listOf(
                MockJointLandlordData.createJointLandlordInvitation(
                    id = 1,
                    email = "first@example.com",
                    createdDate = expiredCreatedDate,
                ),
                MockJointLandlordData.createJointLandlordInvitation(
                    id = 2,
                    email = "second@example.com",
                    createdDate = expiredCreatedDate,
                ),
                MockJointLandlordData.createJointLandlordInvitation(
                    id = 3,
                    email = "third@example.com",
                    createdDate = expiredCreatedDate,
                ),
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(invitations)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))

        expiryService.sendExpiryEmailsForExpiredInvitations()

        verify(mockExpiryEmailNotificationService, times(3)).sendEmailToLandlord(any(), any())
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations marks when expiry email is sent and saves it after sending the email`() {
        val invitations =
            listOf(
                MockJointLandlordData.createJointLandlordInvitation(
                    id = 1,
                    email = "first@example.com",
                    createdDate = expiredCreatedDate,
                ),
                MockJointLandlordData.createJointLandlordInvitation(
                    id = 2,
                    email = "second@example.com",
                    createdDate = expiredCreatedDate,
                ),
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(invitations)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))

        expiryService.sendExpiryEmailsForExpiredInvitations()

        invitations.forEach { invitation ->
            assert(invitation.invitationExpiredEmailSent) { "Expected invitation ${invitation.id} to be marked as expired" }
            verify(mockJointLandlordInvitationRepository).save(invitation)
        }
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations does nothing when there are no expired invitations`() {
        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(emptyList())

        expiryService.sendExpiryEmailsForExpiredInvitations()

        verify(mockExpiryEmailNotificationService, never()).sendEmailToLandlord(any(), any())
        verify(mockJointLandlordInvitationRepository, never()).save(any<JointLandlordInvitation>())
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations continues processing and does not delete the failed invitation when an email send fails`() {
        val failingInvitation =
            MockJointLandlordData.createJointLandlordInvitation(
                id = 1,
                email = "fail@example.com",
                createdDate = expiredCreatedDate,
            )
        val succeedingInvitation =
            MockJointLandlordData.createJointLandlordInvitation(
                id = 2,
                email = "ok@example.com",
                createdDate = expiredCreatedDate,
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(listOf(failingInvitation, succeedingInvitation))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))
        whenever(mockExpiryEmailNotificationService.sendEmailToLandlord(any(), any()))
            .thenThrow(PersistentEmailSendException(NotificationSendFailureReason.UNKNOWN, "boom"))
            .thenAnswer { /* succeed on the second call */ }

        expiryService.sendExpiryEmailsForExpiredInvitations()

        verify(mockJointLandlordInvitationRepository, never()).save(failingInvitation)
        assert(!failingInvitation.invitationExpiredEmailSent) { "Expected failing invitation to not be marked as expired" }
        verify(mockJointLandlordInvitationRepository).save(succeedingInvitation)
        assert(succeedingInvitation.invitationExpiredEmailSent) { "Expected succeeding invitation to be marked as expired" }
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations returns the ids of successfully sent and failed invitations`() {
        val failingInvitation =
            MockJointLandlordData.createJointLandlordInvitation(
                id = 1,
                email = "fail@example.com",
                createdDate = expiredCreatedDate,
            )
        val succeedingInvitation =
            MockJointLandlordData.createJointLandlordInvitation(
                id = 2,
                email = "ok@example.com",
                createdDate = expiredCreatedDate,
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(listOf(failingInvitation, succeedingInvitation))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))
        whenever(mockExpiryEmailNotificationService.sendEmailToLandlord(any(), any()))
            .thenThrow(PersistentEmailSendException(NotificationSendFailureReason.UNKNOWN, "boom"))
            .thenAnswer { /* succeed on the second call */ }

        val result = expiryService.sendExpiryEmailsForExpiredInvitations()

        assertEquals(listOf(2L), result.sentIds)
        assertEquals(listOf(1L), result.failedIds)
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations counts an invitation as failed and not sent when the nudge email fails`() {
        val primaryLandlord = MockLandlordData.createIndividualLandlord(name = "Lois", email = "lois@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(primaryLandlord))
        val invitation =
            MockJointLandlordData.createJointLandlordInvitation(
                id = 1,
                propertyOwnership = propertyOwnership,
                createdDate = expiredCreatedDate,
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(listOf(invitation))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))
        whenever(mockSwapToIndividualNudgeEmailService.sendNudgeEmailIfApplicable(any()))
            .thenThrow(PersistentEmailSendException(NotificationSendFailureReason.UNKNOWN, "boom"))

        val result = expiryService.sendExpiryEmailsForExpiredInvitations()

        assertEquals(emptyList<Long>(), result.sentIds)
        assertEquals(listOf(1L), result.failedIds)
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations calls swap to individual nudge service after processing each invitation`() {
        val primaryLandlord = MockLandlordData.createIndividualLandlord(name = "Lois", email = "lois@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(primaryLandlord))
        val invitation =
            MockJointLandlordData.createJointLandlordInvitation(
                propertyOwnership = propertyOwnership,
                createdDate = expiredCreatedDate,
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(listOf(invitation))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))

        expiryService.sendExpiryEmailsForExpiredInvitations()

        verify(mockSwapToIndividualNudgeEmailService).sendNudgeEmailIfApplicable(propertyOwnership)
    }

    @Test
    fun `sendExpiryEmailsForExpiredInvitations does not call nudge service when email send fails`() {
        val invitation =
            MockJointLandlordData.createJointLandlordInvitation(
                createdDate = expiredCreatedDate,
            )

        whenever(mockJointLandlordInvitationRepository.findAllByInvitationExpiredEmailSentFalse())
            .thenReturn(listOf(invitation))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(any()))
            .thenReturn(URI("https://example.com/landlord/property/1"))
        whenever(mockExpiryEmailNotificationService.sendEmailToLandlord(any(), any()))
            .thenThrow(PersistentEmailSendException(NotificationSendFailureReason.UNKNOWN, "boom"))

        expiryService.sendExpiryEmailsForExpiredInvitations()

        verify(mockSwapToIndividualNudgeEmailService, never()).sendNudgeEmailIfApplicable(any())
    }
}
