package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.atLeast
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.exceptions.NoLandlordEmailRecipientsException
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createIndividualLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrganisationalLandlordUser

class EmailNotificationServiceTests {
    private class TestEmail : EmailTemplateModel {
        override val template = EmailTemplate.JOINT_LANDLORD_INVITATION_ACCEPTED_EMAIL

        override fun toHashMap(): HashMap<String, String> = hashMapOf()
    }

    private val emailDeliveryService: EmailDeliveryService = mock()
    private val notificationQueueService: NotificationQueueService = mock()
    private val emailNotificationService =
        EmailNotificationService<EmailTemplateModel>(emailDeliveryService, notificationQueueService)

    private fun queuedRecipients(): List<String> {
        val recipientCaptor = argumentCaptor<String>()
        verify(notificationQueueService, atLeast(0)).enqueueEmail(recipientCaptor.capture(), any())
        return recipientCaptor.allValues
    }

    @Test
    fun `sendEmailSynchronously delivers directly without queueing`() {
        val email = TestEmail()

        emailNotificationService.sendEmailSynchronously("recipient@example.com", email)

        verify(emailDeliveryService).deliverEmail("recipient@example.com", email)
        verifyNoInteractions(notificationQueueService)
    }

    @Test
    fun `sendEmail queues the email`() {
        val email = TestEmail()

        emailNotificationService.sendEmail("recipient@example.com", email)

        verify(notificationQueueService).enqueueEmail("recipient@example.com", email)
        verifyNoInteractions(emailDeliveryService)
    }

    // TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
    @Test
    fun `sendEmail queues an email to the ADS user sentinel`() {
        val email = TestEmail()

        emailNotificationService.sendEmail(ADS_USER_SENTINEL_EMAIL_ADDRESS, email)

        verify(notificationQueueService).enqueueEmail(ADS_USER_SENTINEL_EMAIL_ADDRESS, email)
        verifyNoInteractions(emailDeliveryService)
    }

    @Test
    fun `sendEmailToLandlord sends to the individual landlord's email`() {
        val landlord = createIndividualLandlord(email = "individual@example.com")
        val email = TestEmail()

        emailNotificationService.sendEmailToLandlord(landlord, email)

        verify(notificationQueueService).enqueueEmail("individual@example.com", email)
        assertEquals(listOf("individual@example.com"), queuedRecipients())
    }

    @Test
    fun `sendEmailToLandlord sends only to the organisation's administrators`() {
        val organisationalLandlord = createOrgLandlord(registrantEmail = "admin@example.com")
        createOrganisationalLandlordUser(
            organisationalLandlord = organisationalLandlord,
            email = "editor@example.com",
            role = OrganisationalLandlordUserRole.EDITOR,
        )
        val email = TestEmail()

        emailNotificationService.sendEmailToLandlord(organisationalLandlord, email)

        verify(notificationQueueService).enqueueEmail("admin@example.com", email)
        assertEquals(listOf("admin@example.com"), queuedRecipients())
    }

    @Test
    fun `sendEmailToLandlord sends to every administrator in the organisation`() {
        val organisationalLandlord = createOrgLandlord(registrantEmail = "admin-one@example.com")
        createOrganisationalLandlordUser(
            organisationalLandlord = organisationalLandlord,
            email = "admin-two@example.com",
            role = OrganisationalLandlordUserRole.ADMIN,
        )
        val email = TestEmail()

        emailNotificationService.sendEmailToLandlord(organisationalLandlord, email)

        verify(notificationQueueService).enqueueEmail("admin-one@example.com", email)
        verify(notificationQueueService).enqueueEmail("admin-two@example.com", email)
        assertEquals(setOf("admin-one@example.com", "admin-two@example.com"), queuedRecipients().toSet())
    }

    @Test
    fun `sendEmailToLandlord throws when the organisation has no administrators`() {
        val organisationalLandlord = createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.EDITOR)
        val email = TestEmail()

        assertThrows<NoLandlordEmailRecipientsException> {
            emailNotificationService.sendEmailToLandlord(organisationalLandlord, email)
        }

        verifyNoInteractions(emailDeliveryService, notificationQueueService)
    }

    @Test
    fun `getLandlordRecipientAddresses returns only the organisation's administrators`() {
        val organisationalLandlord = createOrgLandlord(registrantEmail = "admin@example.com")
        createOrganisationalLandlordUser(
            organisationalLandlord = organisationalLandlord,
            email = "editor@example.com",
            role = OrganisationalLandlordUserRole.EDITOR,
        )

        assertEquals(listOf("admin@example.com"), emailNotificationService.getLandlordRecipientAddresses(organisationalLandlord))
    }

    // TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
    @Test
    fun `getLandlordRecipientAddresses returns the ADS user sentinel for an individual landlord without an email address`() {
        val landlord = createIndividualLandlord(email = null)

        assertEquals(listOf(ADS_USER_SENTINEL_EMAIL_ADDRESS), emailNotificationService.getLandlordRecipientAddresses(landlord))
    }

    @Test
    fun `getLandlordRecipientAddresses throws when the organisation has no administrators`() {
        val organisationalLandlord = createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.EDITOR)

        assertThrows<NoLandlordEmailRecipientsException> {
            emailNotificationService.getLandlordRecipientAddresses(organisationalLandlord)
        }
    }
}
