package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.exceptions.AdsUserSentinelEmailException
import uk.gov.communities.prsdb.webapp.exceptions.NotificationSendFailureReason
import uk.gov.communities.prsdb.webapp.exceptions.NotifyAllowlistException
import uk.gov.communities.prsdb.webapp.exceptions.NotifyCannotSendLettersOnTeamKeyException
import uk.gov.communities.prsdb.webapp.exceptions.PersistentEmailSendException
import uk.gov.communities.prsdb.webapp.exceptions.PersistentLetterSendException
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LetterTeamKeyFallbackEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

class NotificationQueueListenerTests {
    private val emailDeliveryService: EmailDeliveryService = mock()
    private val letterDeliveryService: LetterDeliveryService = mock()

    private fun listener(fallbackAddress: String = "fallback@example.com") =
        NotificationQueueListener(emailDeliveryService, letterDeliveryService, fallbackAddress)

    @Nested
    inner class Emails {
        private val email = TestEmail()
        private val emailRecipient = "recipient@example.com"
        private val emailPayload = QueuedEmail.from(emailRecipient, email).toJson()

        private fun hasSameContentAs(expected: EmailTemplateModel) =
            argThat<EmailTemplateModel> { template == expected.template && toHashMap() == expected.toHashMap() }

        @Test
        fun `receiveNotification delivers the queued email to its recipient`() {
            listener().receiveNotification(emailPayload)

            verify(emailDeliveryService).deliverEmail(eq(emailRecipient), hasSameContentAs(email))
            verifyNoInteractions(letterDeliveryService)
        }

        @Test
        fun `receiveNotification rethrows email delivery failures so the message is retried`() {
            val failure = PersistentEmailSendException(NotificationSendFailureReason.INVALID_REQUEST, "bad request")

            whenever(emailDeliveryService.deliverEmail(any(), any())).thenThrow(failure)

            val thrown = assertThrows<RuntimeException> { listener().receiveNotification(emailPayload) }

            assertEquals(failure, thrown)
        }

        @Test
        fun `receiveNotification re-sends to the fallback address when the recipient is not on the Notify allowlist`() {
            whenever(emailDeliveryService.deliverEmail(eq(emailRecipient), any()))
                .thenThrow(NotifyAllowlistException(NotificationSendFailureReason.TECHNICAL, "not allowlisted"))

            listener().receiveNotification(emailPayload)

            verify(emailDeliveryService).deliverEmail(eq("fallback@example.com"), hasSameContentAs(email))
        }

        @Test
        fun `receiveNotification acknowledges an allowlist rejection when no fallback address is configured`() {
            whenever(emailDeliveryService.deliverEmail(any(), any()))
                .thenThrow(NotifyAllowlistException(NotificationSendFailureReason.TECHNICAL, "not allowlisted"))

            assertDoesNotThrow { listener(fallbackAddress = "").receiveNotification(emailPayload) }
            verify(emailDeliveryService, times(1)).deliverEmail(any(), any())
        }

        @Test
        fun `receiveNotification rethrows when the fallback send fails so the message is retried`() {
            whenever(emailDeliveryService.deliverEmail(eq(emailRecipient), any()))
                .thenThrow(NotifyAllowlistException(NotificationSendFailureReason.TECHNICAL, "not allowlisted"))
            whenever(emailDeliveryService.deliverEmail(eq("fallback@example.com"), any()))
                .thenThrow(TransientEmailSentException(NotificationSendFailureReason.MINUTE_LIMIT, "rate limited"))

            assertThrows<TransientEmailSentException> { listener().receiveNotification(emailPayload) }
        }

        // TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
        @Test
        fun `receiveNotification throws a persistent failure without calling Notify when the recipient is the ADS user sentinel`() {
            val sentinelEmailPayload = QueuedEmail.from(ADS_USER_SENTINEL_EMAIL_ADDRESS, email).toJson()

            assertThrows<AdsUserSentinelEmailException> { listener().receiveNotification(sentinelEmailPayload) }

            verifyNoInteractions(emailDeliveryService)
        }
    }

    @Nested
    inner class Letters {
        private val letter = TestLetter()
        private val letterRecipient = LetterAddressDataModel(listOf("Jane Smith", "2 Other Street", "OT1 1OT"))
        private val letterPayload = QueuedLetter.from(letterRecipient, letter).toJson()

        private fun hasSameContentAs(expected: LetterTemplateModel) =
            argThat<LetterTemplateModel> { template == expected.template && toHashMap() == expected.toHashMap() }

        @Test
        fun `receiveNotification delivers the queued letter to its recipient`() {
            listener().receiveNotification(letterPayload)

            verify(letterDeliveryService).deliverLetter(eq(letterRecipient), hasSameContentAs(letter))
            verifyNoInteractions(emailDeliveryService)
        }

        @Test
        fun `receiveNotification rethrows letter delivery failures so the message is retried`() {
            val failure = PersistentLetterSendException("bad request")

            whenever(letterDeliveryService.deliverLetter(any(), any())).thenThrow(failure)

            val thrown = assertThrows<RuntimeException> { listener().receiveNotification(letterPayload) }

            assertEquals(failure, thrown)
        }

        // The tests below cover behaviour that only applies to letters

        @Test
        fun `receiveNotification emails the letter details to the fallback address when Notify rejects letters on a team key`() {
            // Arrange
            whenever(letterDeliveryService.deliverLetter(any(), any()))
                .thenThrow(NotifyCannotSendLettersOnTeamKeyException("team key"))
            val expectedEmail = LetterTeamKeyFallbackEmail(letter, letterRecipient)

            // Act
            listener().receiveNotification(letterPayload)

            // Assert
            verify(emailDeliveryService).deliverEmail(
                eq("fallback@example.com"),
                argThat<EmailTemplateModel> { template == expectedEmail.template && toHashMap() == expectedEmail.toHashMap() },
            )
        }

        @Test
        fun `receiveNotification acknowledges a team key rejection when no fallback address is configured`() {
            // Arrange
            whenever(letterDeliveryService.deliverLetter(any(), any()))
                .thenThrow(NotifyCannotSendLettersOnTeamKeyException("team key"))

            // Act & Assert
            assertDoesNotThrow { listener(fallbackAddress = "").receiveNotification(letterPayload) }
            verifyNoInteractions(emailDeliveryService)
        }

        @Test
        fun `receiveNotification rethrows when the team key fallback email fails so the message is retried`() {
            // Arrange
            whenever(letterDeliveryService.deliverLetter(any(), any()))
                .thenThrow(NotifyCannotSendLettersOnTeamKeyException("team key"))
            whenever(emailDeliveryService.deliverEmail(any(), any()))
                .thenThrow(TransientEmailSentException(NotificationSendFailureReason.MINUTE_LIMIT, "rate limited"))

            // Act & Assert
            assertThrows<TransientEmailSentException> { listener().receiveNotification(letterPayload) }
        }
    }

    private class TestEmail : EmailTemplateModel {
        override val template = EmailTemplate.entries.first()

        override fun toHashMap() = hashMapOf("emailKey" to "emailValue")
    }

    private class TestLetter : LetterTemplateModel {
        override val template = LetterTemplate.entries.first()

        override fun toHashMap() = hashMapOf("letterKey" to "letterValue")
    }
}
