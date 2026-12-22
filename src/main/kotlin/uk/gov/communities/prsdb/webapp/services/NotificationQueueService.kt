package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.operations.SqsTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.exceptions.NotificationSendFailureReason
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.exceptions.TransientLetterSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

@Service
class NotificationQueueService(
    private val sqsTemplate: SqsTemplate,
    @Value("\${notification-queue.name}") private val queueName: String,
) {
    fun enqueueEmail(
        recipientAddress: String,
        email: EmailTemplateModel,
    ) = send(QueuedEmail.from(recipientAddress, email).toJson()) {
        TransientEmailSentException(
            NotificationSendFailureReason.UNKNOWN,
            "The email could not be added to the notification queue, but retrying may work.",
            it,
        )
    }

    fun enqueueLetter(
        recipientAddress: LetterAddressDataModel,
        letter: LetterTemplateModel,
    ) = send(QueuedLetter.from(recipientAddress, letter).toJson()) {
        TransientLetterSendException("The letter could not be added to the notification queue, but retrying may work.", it)
    }

    private fun send(
        payload: String,
        toSendException: (RuntimeException) -> Exception,
    ) {
        try {
            sqsTemplate.send(queueName, payload)
        } catch (exception: RuntimeException) {
            throw toSendException(exception)
        }
    }
}
