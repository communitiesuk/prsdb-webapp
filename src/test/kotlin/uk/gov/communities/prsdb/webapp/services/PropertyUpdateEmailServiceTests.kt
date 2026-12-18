package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.constants.EMAILS_INTERNAL_AUDIT
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordUser
import uk.gov.communities.prsdb.webapp.exceptions.PersistentLetterSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationBefore2465
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLettingAgentData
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

    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    @Mock
    private lateinit var mockUpdateEmailServiceBefore2465: EmailNotificationService<PropertyUpdateConfirmationBefore2465>

    @Mock
    private lateinit var mockLettingAgentRemovedEmailService:
        EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    @Mock
    private lateinit var mockUserToOrgLandlordUserService: UserToOrgLandlordUserService

    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    @Mock
    private lateinit var mockFeatureFlagManager: FeatureFlagManager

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
                mockUpdateEmailServiceBefore2465,
                mockLettingAgentRemovedEmailService,
                mockCurrentUserService,
                mockUserToOrgLandlordUserService,
                mockFeatureFlagManager,
                mockLetterNotificationService,
            )
        // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
        lenient().`when`(mockFeatureFlagManager.checkFeature(EMAILS_INTERNAL_AUDIT)).thenReturn(true)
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
        verify(mockUpdateEmailService).sendEmail(eq("other@example.com"), any())
        verify(mockUpdateEmailService, never()).sendEmail(eq(ADS_USER_SENTINEL_EMAIL_ADDRESS), any())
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

        verify(mockUpdateEmailService).sendEmail(eq("other@example.com"), any())
    }

    @Test
    fun `sendUpdateEmails sends the update email to the current user as you`() {
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser("acting-user"),
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
        val expectedPrn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = actor.name, email = actor.email))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmail(
            eq(actor.email!!),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == actor.name && this.displayedUpdater == "You" && !this.showResponsibleInset &&
                    this.updatedBullets == bullets && this.propertyRecordUrl == "http://property" &&
                    this.prn == expectedPrn
            },
        )
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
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
        verify(mockUpdateEmailService).sendEmail(eq("other@example.com"), any())
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails notifies you and every other landlord when an individual landlord makes the update`() {
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser("acting-user"),
                name = "James",
                email = "actor@example.com",
            )
        val other = MockLandlordData.createIndividualLandlord(name = "Lois", email = "other@example.com")
        val jointOrg = createJointOrg()
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other, jointOrg))
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = "agent@example.com", propertyOwnership = propertyOwnership)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockPropertyOwnershipService.getLettingAgentAccess(propertyId)).thenReturn(lettingAgentAccess)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = actor.name, email = actor.email))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(lettingAgentAccess.token))
            .thenReturn(URI("http://letting-agent-property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmail(
            eq(actor.email!!),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == actor.name && this.displayedUpdater == "You" && this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq(other.email!!),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == other.name && this.displayedUpdater == actor.name && !this.showResponsibleInset &&
                    this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq(JOINT_ADMIN_EMAIL),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == "Joint Admin" && this.displayedUpdater == actor.name
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq(JOINT_WHOLE_ORG_EMAIL),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == jointOrg.name && this.displayedUpdater == actor.name
            },
        )
        verify(mockUpdateEmailService, never()).sendEmail(eq(JOINT_EDITOR_EMAIL), any())
        verify(mockUpdateEmailService).sendEmail(
            eq("agent@example.com"),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == null && this.displayedUpdater == actor.name &&
                    this.propertyRecordUrl == "http://letting-agent-property"
            },
        )
        verifyNoMoreInteractions(mockUpdateEmailService)
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails notifies you, your org and every other landlord when an org landlord admin makes the update`() {
        val actingOrg =
            MockLandlordData.createOrgLandlord(
                name = "Acting Org",
                email = "acting.org@example.com",
                registrantName = "Acting Admin",
                registrantEmail = "acting.admin@example.com",
                registrantRole = OrganisationalLandlordUserRole.ADMIN,
            )
        val actingAdmin = actingOrg.getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).single().withId(101)
        createOrgUser(actingOrg, 102, "Other Admin", "other.admin@example.com", OrganisationalLandlordUserRole.ADMIN)
        createOrgUser(actingOrg, 103, "Acting Editor", "acting.editor@example.com", OrganisationalLandlordUserRole.EDITOR)
        val jointIndividual = MockLandlordData.createIndividualLandlord(name = "Joint Individual", email = "joint.individual@example.com")
        val jointOrg = createJointOrg()
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actingOrg, jointIndividual, jointOrg))
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = "agent@example.com", propertyOwnership = propertyOwnership)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockPropertyOwnershipService.getLettingAgentAccess(propertyId)).thenReturn(lettingAgentAccess)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingOrg)
        whenever(mockUserToOrgLandlordUserService.getOrganisationalLandlordUserForCurrentUser()).thenReturn(actingAdmin)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = "Acting Admin", email = "acting.admin@example.com"))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(lettingAgentAccess.token))
            .thenReturn(URI("http://letting-agent-property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmail(
            eq("acting.admin@example.com"),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == "Acting Admin" && this.displayedUpdater == "You" && this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq("other.admin@example.com"),
            argThat<PropertyUpdateConfirmation> { this.recipientName == "Other Admin" && this.displayedUpdater == "Acting Admin" },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq("acting.org@example.com"),
            argThat<PropertyUpdateConfirmation> { this.recipientName == actingOrg.name && this.displayedUpdater == "Acting Admin" },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq("joint.individual@example.com"),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == "Joint Individual" && this.displayedUpdater == actingOrg.name &&
                    this.propertyRecordUrl == "http://property"
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq(JOINT_ADMIN_EMAIL),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == "Joint Admin" && this.displayedUpdater == actingOrg.name
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq(JOINT_WHOLE_ORG_EMAIL),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == jointOrg.name && this.displayedUpdater == actingOrg.name
            },
        )
        verify(mockUpdateEmailService, never()).sendEmail(eq(JOINT_EDITOR_EMAIL), any())
        verify(mockUpdateEmailService).sendEmail(
            eq("agent@example.com"),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == null && this.displayedUpdater == actingOrg.name &&
                    this.propertyRecordUrl == "http://letting-agent-property"
            },
        )
        verify(mockUpdateEmailService, never()).sendEmail(eq("acting.editor@example.com"), any())
        verifyNoMoreInteractions(mockUpdateEmailService)
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails only emails the current user when there are no other landlords`() {
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser("acting-user"),
                email = "actor@example.com",
            )
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = actor.name, email = actor.email))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService, times(1)).sendEmail(any(), any())
        verify(mockUpdateEmailService).sendEmail(eq(actor.email!!), any())
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails sends the letting agent the letting agent property link when a landlord makes the update`() {
        val actor =
            MockLandlordData.createIndividualLandlord(
                baseUser = MockLandlordData.createPrsdbUser("acting-user"),
                email = "actor@example.com",
            )
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = "agent@example.com", propertyOwnership = propertyOwnership)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockPropertyOwnershipService.getLettingAgentAccess(propertyId)).thenReturn(lettingAgentAccess)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails(name = actor.name, email = actor.email))
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(lettingAgentAccess.token))
            .thenReturn(URI("http://letting-agent-property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        verify(mockUpdateEmailService).sendEmail(
            eq(actor.email!!),
            argThat<PropertyUpdateConfirmation> { this.propertyRecordUrl == "http://property" },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq("agent@example.com"),
            argThat<PropertyUpdateConfirmation> { this.propertyRecordUrl == "http://letting-agent-property" },
        )
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails notifies all landlords and the letting agent when a letting agent makes the update`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val jointOrg = createJointOrg()
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo, jointOrg))
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = "agent@example.com", propertyOwnership = propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(true)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockPropertyOwnershipService.getLettingAgentAccess(propertyId)).thenReturn(lettingAgentAccess)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(lettingAgentAccess.token))
            .thenReturn(URI("http://letting-agent-property"))

        notifier.sendUpdateEmails(propertyId, bullets)

        listOf(landlordOne, landlordTwo).forEach { landlord ->
            verify(mockUpdateEmailService).sendEmail(
                eq(landlord.email!!),
                argThat<PropertyUpdateConfirmation> {
                    this.recipientName == landlord.name && this.displayedUpdater == "Your letting agent" &&
                        this.showResponsibleInset && this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
                },
            )
        }
        verify(mockUpdateEmailService).sendEmail(
            eq(JOINT_ADMIN_EMAIL),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == "Joint Admin" && this.displayedUpdater == "Your letting agent" && this.showResponsibleInset
            },
        )
        verify(mockUpdateEmailService).sendEmail(
            eq(JOINT_WHOLE_ORG_EMAIL),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == jointOrg.name && this.displayedUpdater == "Your letting agent" && this.showResponsibleInset
            },
        )
        verify(mockUpdateEmailService, never()).sendEmail(eq(JOINT_EDITOR_EMAIL), any())
        verify(mockUpdateEmailService).sendEmail(
            eq("agent@example.com"),
            argThat<PropertyUpdateConfirmation> {
                this.recipientName == null && this.displayedUpdater == "You" && !this.showResponsibleInset &&
                    this.propertyRecordUrl == "http://letting-agent-property"
            },
        )
        verify(mockUpdateEmailService, times(5)).sendEmail(any(), any())
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails throws when a letting agent makes the update but the property has no letting agent`() {
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = propertyId)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(true)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockPropertyOwnershipService.getLettingAgentAccess(propertyId)).thenReturn(null)

        assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

        verifyNoInteractions(mockUpdateEmailService, mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendUpdateEmails throws when there is no acting landlord and the current user is not authorised`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

        verifyNoInteractions(mockUpdateEmailService, mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate notifies all landlords`() {
        val landlordOne = MockLandlordData.createIndividualLandlord(name = "James", email = "one@example.com")
        val landlordTwo = MockLandlordData.createIndividualLandlord(name = "Lois", email = "two@example.com")
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(landlordOne, landlordTwo))
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = "agent@example.com", propertyOwnership = propertyOwnership)
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(true)
        whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(mockPropertyOwnershipService.getLettingAgentAccess(propertyId)).thenReturn(lettingAgentAccess)
        whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))
        whenever(mockAbsoluteUrlProvider.buildLettingAgentPropertyDetailsUri(lettingAgentAccess.token))
            .thenReturn(URI("http://letting-agent-property"))

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        listOf(landlordOne, landlordTwo).forEach { landlord ->
            verify(mockUpdateEmailService).sendEmail(
                eq(landlord.email!!),
                argThat<PropertyUpdateConfirmation> {
                    this.recipientName == landlord.name && this.displayedUpdater == "Your letting agent" && this.showResponsibleInset
                },
            )
        }
        verifyNoInteractions(mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate sends no emails when a landlord makes the update`() {
        val actingLandlord = MockLandlordData.createIndividualLandlord(email = "actor@example.com")
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)

        notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets)

        verifyNoInteractions(mockUpdateEmailService, mockUpdateEmailServiceBefore2465)
    }

    @Test
    fun `sendLettingAgentUpdateEmailsIfLettingAgentUpdate throws when no acting landlord and current user is not authorised`() {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
        whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

        assertThrows<ResponseStatusException> { notifier.sendLettingAgentUpdateEmailsIfLettingAgentUpdated(propertyId, bullets) }

        verifyNoInteractions(mockUpdateEmailService, mockUpdateEmailServiceBefore2465)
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

    // TODO PDJB-2468: Remove these tests when the EMAILS_INTERNAL_AUDIT flag is removed
    private fun createJointOrg(): OrganisationalLandlord {
        val jointOrg =
            MockLandlordData.createOrgLandlord(
                name = "Joint Org",
                email = JOINT_WHOLE_ORG_EMAIL,
                registrantName = "Joint Admin",
                registrantEmail = JOINT_ADMIN_EMAIL,
                registrantRole = OrganisationalLandlordUserRole.ADMIN,
            )
        jointOrg.getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).single().withId(201)
        createOrgUser(jointOrg, 202, "Joint Editor", JOINT_EDITOR_EMAIL, OrganisationalLandlordUserRole.EDITOR)
        return jointOrg
    }

    private fun createOrgUser(
        organisationalLandlord: OrganisationalLandlord,
        id: Long,
        name: String,
        email: String,
        role: OrganisationalLandlordUserRole,
    ) = MockLandlordData
        .createOrganisationalLandlordUser(
            organisationalLandlord = organisationalLandlord,
            name = name,
            email = email,
            role = role,
        ).withId(id)

    private fun OrganisationalLandlordUser.withId(id: Long): OrganisationalLandlordUser {
        ReflectionTestUtils.setField(this, "id", id)
        return this
    }

    companion object {
        private const val JOINT_WHOLE_ORG_EMAIL = "joint.org@example.com"
        private const val JOINT_ADMIN_EMAIL = "joint.admin@example.com"
        private const val JOINT_EDITOR_EMAIL = "joint.editor@example.com"
    }

    @Nested
    inner class WhenEmailsInternalAuditIsDisabled {
        @BeforeEach
        fun setUpFeatureFlag() {
            lenient().`when`(mockFeatureFlagManager.checkFeature(EMAILS_INTERNAL_AUDIT)).thenReturn(false)
        }

        @Test
        fun `sendUpdateEmails sends a letter instead of an email to an acting landlord with no email when given a letter builder`() {
            val actor = MockLandlordData.createIndividualLandlord(name = "Kim Chi", email = null)
            val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor))
            whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
            whenever(mockCurrentUserService.getRegisteredUserDetails())
                .thenReturn(RegisteredUserDetails(name = "Kim Chi", email = null))

            notifier.sendUpdateEmails(propertyId, bullets, buildAdsLetter)

            verify(mockLetterNotificationService).sendLetter(letterAddressFor("Kim Chi", actor), stubLetter)
            verifyNoInteractions(mockUpdateEmailServiceBefore2465)
            assertEquals(PropertyUpdater.YOU, capturedLetterDetails.single().updater)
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
            verify(mockUpdateEmailServiceBefore2465).sendEmail(eq("actor@example.com"), any())
            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(eq(emailLandlord), any())
            verify(mockUpdateEmailServiceBefore2465, never()).sendEmailToLandlord(eq(adsLandlord), any())
            assertEquals(PropertyUpdater.JOINT_LANDLORD, capturedLetterDetails.single().updater)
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

            verify(mockUpdateEmailServiceBefore2465).sendEmail(
                eq("current-user@example.com"),
                argThat<PropertyUpdateConfirmationBefore2465> {
                    this.recipientName == "Current User" && this.updater == PropertyUpdater.YOU &&
                        this.updatedBullets == bullets && this.propertyRecordUrl == "http://property" &&
                        this.prn == expectedPrn
                },
            )
        }

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        @Test
        fun `sendUpdateEmails sends confirmation to the ADS user sentinel and notifies other landlords when current user has no email`() {
            val actor = MockLandlordData.createIndividualLandlord(email = null)
            val other = MockLandlordData.createIndividualLandlord(email = "other@example.com")
            val ownership = MockLandlordData.createPropertyOwnership(id = propertyId, landlords = mutableSetOf(actor, other))
            whenever(mockPropertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(ownership)
            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actor)
            whenever(mockCurrentUserService.getRegisteredUserDetails())
                .thenReturn(RegisteredUserDetails(name = "Current User", email = null))
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyId)).thenReturn(URI("http://property"))

            notifier.sendUpdateEmails(propertyId, bullets)

            verify(mockUpdateEmailServiceBefore2465).sendEmail(eq(ADS_USER_SENTINEL_EMAIL_ADDRESS), any())
            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(eq(other), any())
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

            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(
                eq(other),
                argThat<PropertyUpdateConfirmationBefore2465> {
                    this.recipientName == other.name && this.updater == PropertyUpdater.JOINT_LANDLORD &&
                        this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
                },
            )
            verify(mockUpdateEmailServiceBefore2465, never()).sendEmailToLandlord(eq(actor), any())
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

            verify(mockUpdateEmailServiceBefore2465, never()).sendEmailToLandlord(any(), any())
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

            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(
                eq(landlordOne),
                argThat<PropertyUpdateConfirmationBefore2465> {
                    this.recipientName == landlordOne.name && this.updater == PropertyUpdater.LETTING_AGENT &&
                        this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
                },
            )
            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(eq(landlordTwo), any())
            verify(mockUpdateEmailServiceBefore2465, never()).sendEmail(any(), any())
        }

        @Test
        fun `sendUpdateEmails throws when there is no acting landlord and the current user is not authorised to edit`() {
            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)).thenReturn(false)

            assertThrows<ResponseStatusException> { notifier.sendUpdateEmails(propertyId, bullets) }

            verify(mockUpdateEmailServiceBefore2465, never()).sendEmail(any(), any())
            verify(mockUpdateEmailServiceBefore2465, never()).sendEmailToLandlord(any(), any())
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

            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(
                eq(landlordOne),
                argThat<PropertyUpdateConfirmationBefore2465> {
                    this.recipientName == landlordOne.name && this.updater == PropertyUpdater.LETTING_AGENT &&
                        this.updatedBullets == bullets && this.propertyRecordUrl == "http://property"
                },
            )
            verify(mockUpdateEmailServiceBefore2465).sendEmailToLandlord(eq(landlordTwo), any())
            verify(mockUpdateEmailServiceBefore2465, never()).sendEmail(any(), any())
        }
    }
}
