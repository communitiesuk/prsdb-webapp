package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.operations.SqsTemplate
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.exceptions.TransientLetterSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

class NotificationQueueServiceTests {
    private val sqsTemplate: SqsTemplate = mock()
    private val notificationQueueService = NotificationQueueService(sqsTemplate, "test-notification-queue")

    private val email = TestEmail()

    private val letter = TestLetter()

    private val address = LetterAddressDataModel(listOf("Jane Smith", "2 Other Street", "OT1 1OT"))

    @Test
    fun `enqueueEmail throws a TransientEmailSentException when sending fails`() {
        whenever(sqsTemplate.send(any<String>(), any<String>())).thenThrow(RuntimeException("SQS unavailable"))

        assertThrows<TransientEmailSentException> { notificationQueueService.enqueueEmail("recipient@example.com", email) }
    }

    @Test
    fun `enqueueLetter throws a TransientLetterSendException when sending fails`() {
        whenever(sqsTemplate.send(any<String>(), any<String>())).thenThrow(RuntimeException("SQS unavailable"))

        assertThrows<TransientLetterSendException> { notificationQueueService.enqueueLetter(address, letter) }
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
