package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate

// TODO: PDJB-2551: Remove this test file
class LegacyEmailQueueListenerTests {
    private val notificationQueueListener: NotificationQueueListener = mock()

    @Test
    fun `receiveEmail delivers an email queued without a type discriminator`() {
        LegacyEmailQueueListener(notificationQueueListener).receiveEmail(
            """{"template":"${TEST_EMAIL_TEMPLATE.name}","recipientAddress":"a@example.com","personalisation":{"k":"v"}}""",
        )

        verify(notificationQueueListener).deliverNotification(
            QueuedEmail(TEST_EMAIL_TEMPLATE, "a@example.com", mapOf("k" to "v")),
        )
    }
}

// Any template will do, as this test only covers deserialisation
private val TEST_EMAIL_TEMPLATE = EmailTemplate.entries.first()
