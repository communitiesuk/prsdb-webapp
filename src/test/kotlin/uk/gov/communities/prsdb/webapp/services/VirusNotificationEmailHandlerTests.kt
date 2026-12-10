package uk.gov.communities.prsdb.webapp.services

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.transaction.support.TransactionSynchronizationManager
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.database.entity.VirusScanCallback
import uk.gov.communities.prsdb.webapp.database.repository.LandlordRepository
import uk.gov.communities.prsdb.webapp.database.repository.LettingAgentAccessRepository
import uk.gov.communities.prsdb.webapp.database.repository.OrganisationalLandlordUserRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipRepository
import uk.gov.communities.prsdb.webapp.database.repository.SavedJourneyStateRepository
import uk.gov.communities.prsdb.webapp.exceptions.NoLandlordEmailRecipientsException
import uk.gov.communities.prsdb.webapp.exceptions.NotificationSendFailureReason
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LettingAgentVirusScanUnsuccessfulEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.VirusScanUnsuccessfulEmail
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLettingAgentData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPrsdbUserData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockSavedJourneyStateData
import java.net.URI
import java.util.Optional

class VirusNotificationEmailHandlerTests {
    private lateinit var virusNotificationEmailHandler: VirusNotificationEmailHandler

    private lateinit var emailNotificationService: EmailNotificationService<EmailTemplateModel>
    private lateinit var propertyOwnershipRepository: PropertyOwnershipRepository
    private lateinit var landlordRepository: LandlordRepository
    private lateinit var lettingAgentAccessRepository: LettingAgentAccessRepository
    private lateinit var organisationalLandlordUserRepository: OrganisationalLandlordUserRepository
    private lateinit var savedJourneyStateRepository: SavedJourneyStateRepository
    private lateinit var landlordUserEmailService: LandlordUserEmailService
    private lateinit var absoluteUrlProvider: AbsoluteUrlProvider

    private val virusMonitoringEmail = "support@example.com"

    @BeforeEach
    fun setup() {
        emailNotificationService = mock()
        propertyOwnershipRepository = mock()
        landlordRepository = mock()
        lettingAgentAccessRepository = mock()
        organisationalLandlordUserRepository = mock()
        savedJourneyStateRepository = mock()
        landlordUserEmailService = mock()
        absoluteUrlProvider = mock()
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("http://dashboard"))
        virusNotificationEmailHandler =
            VirusNotificationEmailHandler(
                emailNotificationService,
                propertyOwnershipRepository,
                landlordRepository,
                lettingAgentAccessRepository,
                organisationalLandlordUserRepository,
                savedJourneyStateRepository,
                landlordUserEmailService,
                absoluteUrlProvider,
                virusMonitoringEmail,
            )
    }

    @ParameterizedTest
    @EnumSource(CertificateType::class)
    fun `handleCallback for monitoring email sends an email addressed to a generic landlord to the monitoring team`(
        testType: CertificateType,
    ) {
        // Arrange
        val (callback, _) = arrangeOwnedPropertyUploadCallback(expectedCertType(testType), listOf("test@example.com"))

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, testType)
        val encodedCallbackData =
            Json.encodeToString<EmailNotificationData>(EmailNotificationData.VirusMonitoringEmailNotification(callbackData))
        virusNotificationEmailHandler.handleCallback(VirusScanCallback(mock(), encodedCallbackData))

        // Assert
        verify(emailNotificationService).sendEmail(eq(virusMonitoringEmail), eq(callback.expectedEmailFor("landlord")))
        verify(emailNotificationService).sendEmail(any(), any())
    }

    @ParameterizedTest
    @EnumSource(CertificateType::class)
    fun `handleCallback for send owner email sends email to every landlord on the property`(testType: CertificateType) {
        // Arrange
        val landlordEmails = listOf("landlord1@example.com", "landlord2@example.com", "landlord3@example.com")
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallback(
                expectedCertType(testType),
                landlordEmails,
            )

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, testType)
        val encodedCallbackData = Json.encodeToString<EmailNotificationData>(callbackData)
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), encodedCallbackData),
        )

        // Assert
        assertEmailSentToLandlords(landlords, callback)
        verify(emailNotificationService, times(landlords.size)).sendEmail(any(), any())
    }

    @ParameterizedTest
    @EnumSource(CertificateType::class)
    fun `handleCallback for send owner email sends the letting agent email to the letting agent if present`(testType: CertificateType) {
        // Arrange
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallback(
                expectedCertType(testType),
                listOf("landlord1@example.com", "landlord2@example.com"),
            )
        arrangeLettingAgent(callback.ownership)

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, testType)
        virusNotificationEmailHandler.handleCallback(VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(callbackData)))

        // Assert
        assertEmailSentToLandlords(landlords, callback)
        verify(emailNotificationService).sendEmail(eq(LETTING_AGENT_EMAIL), eq(callback.expectedLettingAgentEmail()))
        verify(emailNotificationService, times(landlords.size + 1)).sendEmail(any(), any())
    }

    @Test
    fun `handleCallback for monitoring email does not email the letting agent`() {
        // Arrange
        val (callback, _) = arrangeOwnedPropertyUploadCallback(expectedCertType(CertificateType.Eicr), listOf("landlord1@example.com"))
        arrangeLettingAgent(callback.ownership)

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.Eicr)
        val encodedCallbackData =
            Json.encodeToString<EmailNotificationData>(EmailNotificationData.VirusMonitoringEmailNotification(callbackData))
        virusNotificationEmailHandler.handleCallback(VirusScanCallback(mock(), encodedCallbackData))

        // Assert
        verify(emailNotificationService).sendEmail(eq(virusMonitoringEmail), eq(callback.expectedEmailFor("landlord")))
        verify(emailNotificationService, never()).sendEmail(eq(LETTING_AGENT_EMAIL), any())
        verify(emailNotificationService).sendEmail(any(), any())
    }

    @Test
    fun `handleCallback for send owner email sends email to the landlords of an inactive property`() {
        // Arrange
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallback(
                expectedCertType(CertificateType.GasSafetyCert),
                listOf("landlord@example.com"),
                isActive = false,
            )

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.GasSafetyCert)
        val encodedCallbackData = Json.encodeToString<EmailNotificationData>(callbackData)
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), encodedCallbackData),
        )

        // Assert
        assertEmailSentToLandlords(landlords, callback)
    }

    @Test
    fun `handleCallback for send owner email sends email to a sole organisational landlord`() {
        // Arrange
        val orgEmail = "org-registrant@example.com"
        val orgLandlord = MockLandlordData.createOrgLandlord(registrantEmail = orgEmail)
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallbackForLandlords(
                expectedCertType(CertificateType.GasSafetyCert),
                listOf(orgLandlord),
            )

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.GasSafetyCert)
        val encodedCallbackData = Json.encodeToString<EmailNotificationData>(callbackData)
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), encodedCallbackData),
        )

        // Assert
        assertEmailSentToLandlords(landlords, callback)
        verify(emailNotificationService, times(landlords.size)).sendEmail(any(), any())
    }

    @Test
    fun `handleCallback for send owner email sends email to individual and organisational joint landlords`() {
        // Arrange
        val individualLandlord = MockLandlordData.createIndividualLandlord(name = "Ivy Individual", email = "landlord1@example.com")
        val orgLandlord = MockLandlordData.createOrgLandlord(name = "Acme Lettings", registrantEmail = "org-registrant@example.com")
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallbackForLandlords(
                expectedCertType(CertificateType.GasSafetyCert),
                listOf(individualLandlord, orgLandlord),
            )

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.GasSafetyCert)
        virusNotificationEmailHandler.handleCallback(VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(callbackData)))

        // Assert
        assertEmailSentToLandlords(landlords, callback)
        verify(emailNotificationService, times(landlords.size)).sendEmail(any(), any())
    }

    @Test
    fun `handleCallback for send owner email links to the dashboard`() {
        // Arrange
        val (callback, _) = arrangeOwnedPropertyUploadCallback(expectedCertType(CertificateType.Eicr), listOf("landlord1@example.com"))

        // Act
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.Eicr)
        virusNotificationEmailHandler.handleCallback(VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(callbackData)))

        // Assert
        verify(absoluteUrlProvider).buildLandlordDashboardUri()
        verify(absoluteUrlProvider, never()).buildPropertyDetailsUri(any())
    }

    @Test
    fun `handleCallback only sends emails once the transaction commits`() {
        // Arrange
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallback(expectedCertType(CertificateType.GasSafetyCert), listOf("landlord1@example.com"))
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.GasSafetyCert)
        TransactionSynchronizationManager.initSynchronization()
        try {
            // Act
            virusNotificationEmailHandler.handleCallback(
                VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(callbackData)),
            )

            // Assert
            verify(emailNotificationService, never()).sendEmail(any(), any())
            TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
            verify(emailNotificationService).sendEmail(eq(landlordRecipientAddress(0)), eq(callback.expectedEmailFor(landlords[0].name)))
        } finally {
            TransactionSynchronizationManager.clearSynchronization()
        }
    }

    @Test
    fun `handleCallback sends the remaining emails when one fails to send`() {
        // Arrange
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallback(
                expectedCertType(CertificateType.GasSafetyCert),
                listOf("landlord1@example.com", "landlord2@example.com"),
            )
        doThrow(TransientEmailSentException(NotificationSendFailureReason.MINUTE_LIMIT, "rate limited"))
            .whenever(emailNotificationService)
            .sendEmail(eq(landlordRecipientAddress(0)), any())
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.GasSafetyCert)

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(callbackData)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq(landlordRecipientAddress(1)), eq(callback.expectedEmailFor(landlords[1].name)))
    }

    @Test
    fun `handleCallback throws without sending any emails when a landlord has no email recipients`() {
        // Arrange
        val (callback, landlords) =
            arrangeOwnedPropertyUploadCallback(
                expectedCertType(CertificateType.GasSafetyCert),
                listOf("landlord1@example.com", "landlord2@example.com"),
            )
        whenever(emailNotificationService.getLandlordRecipientAddresses(landlords[1]))
            .thenThrow(NoLandlordEmailRecipientsException(landlords[1].id))
        val callbackData = EmailNotificationData.OwnerEmailNotification(callback.ownershipId, CertificateType.GasSafetyCert)
        TransactionSynchronizationManager.initSynchronization()
        try {
            // Act & Assert
            assertThrows<NoLandlordEmailRecipientsException> {
                virusNotificationEmailHandler.handleCallback(
                    VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(callbackData)),
                )
            }
            verify(emailNotificationService, never()).sendEmail(any(), any())
        } finally {
            TransactionSynchronizationManager.clearSynchronization()
        }
    }

    private fun expectedCertType(certType: CertificateType) =
        when (certType) {
            CertificateType.GasSafetyCert -> "Gas safety certificate"
            CertificateType.Eicr -> "EICR"
            CertificateType.Eic -> "EIC"
        }

    private fun createSavedJourneyState(
        journeyId: String,
        userId: String,
    ) = MockSavedJourneyStateData.createSavedJourneyState(
        journeyId = journeyId,
        serializedState = MockSavedJourneyStateData.createSerialisedStateWithSingleLineAddress("1 Main St, Anytown"),
        baseUser = MockPrsdbUserData.createPrsdbUser(userId),
    )

    private fun arrangeSavedJourneyStateForUser(
        journeyId: String,
        userId: String,
    ) {
        whenever(savedJourneyStateRepository.findByJourneyIdAndUser_Id(journeyId, userId))
            .thenReturn(createSavedJourneyState(journeyId, userId))
    }

    private fun arrangeSavedJourneyStateForUsers(
        journeyId: String,
        baseUserIds: Collection<String>,
        savedJourneyStateUserId: String = baseUserIds.first(),
    ) {
        whenever(savedJourneyStateRepository.findFirstByJourneyIdAndUser_IdIn(journeyId, baseUserIds))
            .thenReturn(createSavedJourneyState(journeyId, savedJourneyStateUserId))
    }

    private fun arrangeUserDetails(
        userId: String,
        name: String,
        email: String?,
    ) {
        whenever(landlordUserEmailService.getUserDetailsByBaseUserId(userId))
            .thenReturn(LandlordUserDetails(name = name, email = email))
    }

    private fun expectedIncompletePropertyEmail(
        certType: CertificateType,
        recipientName: String,
    ) = VirusScanUnsuccessfulEmail(
        recipientName = recipientName,
        certificateType = expectedCertType(certType),
        propertyAddress = "1 Main St\nAnytown\nEngland",
        dashboardUrl = "http://dashboard",
    )

    @ParameterizedTest
    @EnumSource(CertificateType::class)
    fun `handleCallback for incomplete property with a userId emails that user`(certType: CertificateType) {
        // Arrange
        arrangeSavedJourneyStateForUser(journeyId = "journey-1", userId = "subject-1")
        arrangeUserDetails("subject-1", "Jane Smith", "jane@example.com")
        val expectedEmail = expectedIncompletePropertyEmail(certType, "Jane Smith")
        val data =
            EmailNotificationData.IncompletePropertyEmailNotification(
                "journey-1",
                certType,
                landlordId = 7L,
                userId = "subject-1",
            )

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq("jane@example.com"), eq(expectedEmail))
        verify(emailNotificationService, never()).getLandlordRecipientAddresses(any())
        verify(landlordRepository, never()).findById(any())
    }

    @Test
    fun `handleCallback for incomplete property with a userId throws when the saved journey state cannot be found`() {
        // Arrange
        whenever(savedJourneyStateRepository.findByJourneyIdAndUser_Id("journey-1", "subject-1")).thenReturn(null)
        val data =
            EmailNotificationData.IncompletePropertyEmailNotification(
                "journey-1",
                CertificateType.Eicr,
                landlordId = 7L,
                userId = "subject-1",
            )

        // Act, Assert
        assertThrows<IllegalStateException> {
            virusNotificationEmailHandler.handleCallback(
                VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
            )
        }
    }

    @ParameterizedTest
    @EnumSource(CertificateType::class)
    fun `handleCallback for incomplete-property monitoring email sends an email addressed to a generic landlord to the monitoring team`(
        certType: CertificateType,
    ) {
        // Arrange
        arrangeSavedJourneyStateForUser(journeyId = "journey-1", userId = "subject-1")
        arrangeUserDetails("subject-1", "Jane Smith", "jane@example.com")
        val expectedEmail = expectedIncompletePropertyEmail(certType, "landlord")
        val inner =
            EmailNotificationData.IncompletePropertyEmailNotification(
                "journey-1",
                certType,
                landlordId = 7L,
                userId = "subject-1",
            )
        val data = EmailNotificationData.VirusMonitoringEmailNotification(inner)

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq(virusMonitoringEmail), eq(expectedEmail))
        verify(emailNotificationService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `handleCallback for incomplete property sends the email to the ADS user sentinel address when the user has no email address`() {
        // Arrange
        arrangeSavedJourneyStateForUser(journeyId = "journey-1", userId = "subject-1")
        arrangeUserDetails("subject-1", "Jane Smith", null)
        val expectedEmail = expectedIncompletePropertyEmail(CertificateType.Eicr, "Jane Smith")
        val data =
            EmailNotificationData.IncompletePropertyEmailNotification(
                "journey-1",
                CertificateType.Eicr,
                landlordId = 7L,
                userId = "subject-1",
            )

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq(ADS_USER_SENTINEL_EMAIL_ADDRESS), eq(expectedEmail))
    }

    @Test
    fun `handleCallback for incomplete-property monitoring email sends to the monitoring team when the user has no email address`() {
        // Arrange
        arrangeSavedJourneyStateForUser(journeyId = "journey-1", userId = "subject-1")
        arrangeUserDetails("subject-1", "Jane Smith", null)
        val expectedEmail = expectedIncompletePropertyEmail(CertificateType.Eicr, "landlord")
        val inner =
            EmailNotificationData.IncompletePropertyEmailNotification(
                "journey-1",
                CertificateType.Eicr,
                landlordId = 7L,
                userId = "subject-1",
            )
        val data = EmailNotificationData.VirusMonitoringEmailNotification(inner)

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq(virusMonitoringEmail), eq(expectedEmail))
    }

    // TODO PDJB-1919: Remove the legacy (no userId) tests below once all saved notifications have a userId
    @Test
    fun `handleCallback for legacy incomplete property notification without a userId emails the individual landlord user`() {
        // Arrange
        val landlord =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockPrsdbUserData.createPrsdbUser("subject-1"),
                name = "Jane Smith",
                email = "jane@example.com",
            )
        doReturn(Optional.of(landlord)).whenever(landlordRepository).findById(7L)
        arrangeSavedJourneyStateForUsers(journeyId = "journey-1", baseUserIds = listOf("subject-1"))
        arrangeUserDetails("subject-1", "Jane Smith", "jane@example.com")
        val expectedEmail = expectedIncompletePropertyEmail(CertificateType.Eicr, "Jane Smith")
        val data = EmailNotificationData.IncompletePropertyEmailNotification("journey-1", CertificateType.Eicr, landlordId = 7L)

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq("jane@example.com"), eq(expectedEmail))
        verify(emailNotificationService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `handleCallback for legacy incomplete property notification without a userId emails only the org user who owns the journey`() {
        // Arrange
        val firstUser = MockPrsdbUserData.createPrsdbUser("org-subuser-1")
        val secondUser = MockPrsdbUserData.createPrsdbUser("org-subuser-2")
        val orgLandlord =
            MockLandlordData.createOrgLandlord(
                baseUser = firstUser,
                name = "Org Landlord",
                registrantEmail = "org-admin@example.com",
            )
        doReturn(Optional.of(orgLandlord)).whenever(landlordRepository).findById(9L)
        whenever(organisationalLandlordUserRepository.findByOrganisationalLandlord(orgLandlord))
            .thenReturn(
                listOf(
                    MockLandlordData.createOrganisationalLandlordUser(baseUser = firstUser, organisationalLandlord = orgLandlord),
                    MockLandlordData.createOrganisationalLandlordUser(baseUser = secondUser, organisationalLandlord = orgLandlord),
                ),
            )
        arrangeSavedJourneyStateForUsers(
            journeyId = "journey-1",
            baseUserIds = listOf("org-subuser-1", "org-subuser-2"),
            savedJourneyStateUserId = "org-subuser-2",
        )
        arrangeUserDetails("org-subuser-2", "Second User", "second@example.com")
        val expectedEmail = expectedIncompletePropertyEmail(CertificateType.GasSafetyCert, "Second User")
        val data =
            EmailNotificationData.IncompletePropertyEmailNotification("journey-1", CertificateType.GasSafetyCert, landlordId = 9L)

        // Act
        virusNotificationEmailHandler.handleCallback(
            VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
        )

        // Assert
        verify(emailNotificationService).sendEmail(eq("second@example.com"), eq(expectedEmail))
        verify(emailNotificationService, never()).getLandlordRecipientAddresses(any())
    }

    @Test
    fun `handleCallback for legacy incomplete property notification throws when the landlord cannot be found`() {
        // Arrange
        doReturn(Optional.empty<Landlord>()).whenever(landlordRepository).findById(7L)
        val data =
            EmailNotificationData.IncompletePropertyEmailNotification("journey-1", CertificateType.Eicr, landlordId = 7L)

        // Act, Assert
        assertThrows<IllegalStateException> {
            virusNotificationEmailHandler.handleCallback(
                VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
            )
        }
    }

    @Test
    fun `handleCallback for legacy incomplete property notification throws when the saved journey state cannot be found`() {
        // Arrange
        val landlord =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockPrsdbUserData.createPrsdbUser("subject-1"),
            )
        doReturn(Optional.of(landlord)).whenever(landlordRepository).findById(7L)
        whenever(savedJourneyStateRepository.findFirstByJourneyIdAndUser_IdIn("journey-1", listOf("subject-1"))).thenReturn(null)
        val data =
            EmailNotificationData.IncompletePropertyEmailNotification("journey-1", CertificateType.Eicr, landlordId = 7L)

        // Act, Assert
        assertThrows<IllegalStateException> {
            virusNotificationEmailHandler.handleCallback(
                VirusScanCallback(mock(), Json.encodeToString<EmailNotificationData>(data)),
            )
        }
    }

    private data class OwnedPropertyCallback(
        val ownership: PropertyOwnership,
        val certificateType: String,
    ) {
        val ownershipId get() = ownership.id

        fun expectedEmailFor(recipientName: String) =
            VirusScanUnsuccessfulEmail(
                recipientName = recipientName,
                certificateType = certificateType,
                propertyAddress = "123 Main St\nAnytown\nEngland",
                dashboardUrl = "http://dashboard",
            )

        fun expectedLettingAgentEmail() =
            LettingAgentVirusScanUnsuccessfulEmail(
                certificateType = certificateType,
                propertyAddress = "123 Main St\nAnytown\nEngland",
            )
    }

    private fun arrangeLettingAgent(ownership: PropertyOwnership) {
        whenever(lettingAgentAccessRepository.findByPropertyOwnershipId(ownership.id))
            .thenReturn(MockLettingAgentData.createLettingAgentAccess(invitedEmail = LETTING_AGENT_EMAIL, propertyOwnership = ownership))
    }

    private fun arrangeOwnedPropertyUploadCallback(
        bodyCertificateType: String,
        emailAddresses: List<String>,
        isActive: Boolean = true,
    ): Pair<OwnedPropertyCallback, List<Landlord>> =
        arrangeOwnedPropertyUploadCallbackForLandlords(
            bodyCertificateType,
            emailAddresses.mapIndexed { index, email ->
                MockLandlordData.createIndividualLandlord(name = "Landlord $index", email = email)
            },
            isActive,
        )

    private fun arrangeOwnedPropertyUploadCallbackForLandlords(
        bodyCertificateType: String,
        landlords: List<Landlord>,
        isActive: Boolean = true,
    ): Pair<OwnedPropertyCallback, List<Landlord>> {
        val ownership =
            MockLandlordData.createPropertyOwnership(
                landlords = landlords.toMutableSet(),
                address = MockLandlordData.createAddress(singleLineAddress = "123 Main St, Anytown"),
                isOccupied = true,
                isActive = isActive,
            )

        whenever(propertyOwnershipRepository.findById(ownership.id)).thenReturn(Optional.of(ownership))
        landlords.forEachIndexed { index, landlord ->
            whenever(emailNotificationService.getLandlordRecipientAddresses(landlord)).thenReturn(listOf(landlordRecipientAddress(index)))
        }

        return Pair(OwnedPropertyCallback(ownership, bodyCertificateType), landlords)
    }

    private fun landlordRecipientAddress(landlordIndex: Int) = "landlord-recipient-$landlordIndex@example.com"

    private fun assertEmailSentToLandlords(
        landlords: List<Landlord>,
        callback: OwnedPropertyCallback,
    ) {
        landlords.forEachIndexed { index, landlord ->
            verify(emailNotificationService).sendEmail(
                eq(landlordRecipientAddress(index)),
                eq(callback.expectedEmailFor(landlord.name)),
            )
        }
    }

    companion object {
        private const val LETTING_AGENT_EMAIL = "agent@example.com"
    }
}
