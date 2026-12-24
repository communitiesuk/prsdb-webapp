package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.annotation.SqsListener
import kotlinx.serialization.json.Json
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.config.NotificationQueueListenerConfig.Companion.NOTIFICATION_QUEUE_LISTENER_CONTAINER_FACTORY
import uk.gov.communities.prsdb.webapp.config.NotificationQueueListenerConfig.Companion.NOTIFICATION_QUEUE_LISTENER_PROFILES
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.exceptions.AdsUserSentinelEmailException
import uk.gov.communities.prsdb.webapp.exceptions.NotifyAllowlistException
import uk.gov.communities.prsdb.webapp.exceptions.NotifyCannotSendLettersOnTeamKeyException
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedLetter
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedNotification
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LetterTeamKeyFallbackEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

@Service
@Profile(NOTIFICATION_QUEUE_LISTENER_PROFILES)
class NotificationQueueListener(
    private val emailDeliveryService: EmailDeliveryService,
    private val letterDeliveryService: LetterDeliveryService,
    @Value("\${notify.allowlist-fallback-address}") private val allowlistFallbackAddress: String,
) {
    @SqsListener(queueNames = ["\${notification-queue.name}"], factory = NOTIFICATION_QUEUE_LISTENER_CONTAINER_FACTORY)
    fun receiveNotification(payload: String) = deliverNotification(Json.decodeFromString<QueuedNotification>(payload))

    fun deliverNotification(notification: QueuedNotification) {
        when (notification) {
            is QueuedEmail -> receiveEmail(notification)
            is QueuedLetter -> receiveLetter(notification)
        }
    }

    private fun receiveEmail(queuedEmail: QueuedEmail) {
        val email = queuedEmail.toEmailTemplateModel()
        // TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
        if (queuedEmail.recipientAddress == ADS_USER_SENTINEL_EMAIL_ADDRESS) {
            throw AdsUserSentinelEmailException(email.template.name)
        }
        try {
            emailDeliveryService.deliverEmail(queuedEmail.recipientAddress, email)
        } catch (exception: NotifyAllowlistException) {
            resendToAllowlistFallback(queuedEmail, email)
        }
    }

    private fun receiveLetter(queuedLetter: QueuedLetter) {
        val recipientAddress = queuedLetter.toLetterAddressDataModel()
        val letter = queuedLetter.toLetterTemplateModel()
        try {
            letterDeliveryService.deliverLetter(recipientAddress, letter)
        } catch (exception: NotifyCannotSendLettersOnTeamKeyException) {
            sendLetterToTeamKeyFallback(recipientAddress, letter)
        }
    }

    private fun resendToAllowlistFallback(
        queuedEmail: QueuedEmail,
        email: EmailTemplateModel,
    ) {
        val rejection = "${email.template.name} email to ${queuedEmail.recipientAddress} was rejected by the Notify allowlist"
        if (allowlistFallbackAddress.isBlank()) {
            println("$rejection and no fallback address is configured, so it has been dropped.")
            return
        }
        println("$rejection, so it is being re-sent to the fallback address.")
        emailDeliveryService.deliverEmail(allowlistFallbackAddress, email)
    }

    /**
     * We can't send letters on pre-prod deployed environments.
     * So, instead send an email with all the information we would've sent.
     * This can be used to verify as best we can during QAs that a letter would've been sent with the correct information.
     */
    private fun sendLetterToTeamKeyFallback(
        recipientAddress: LetterAddressDataModel,
        letter: LetterTemplateModel,
    ) {
        val rejection = "${letter.template.name} letter was rejected by Notify because letters cannot be sent with a team API key"
        if (allowlistFallbackAddress.isBlank()) {
            println("$rejection and no fallback address is configured, so it has been dropped.")
            return
        }
        println("$rejection, so its details are being emailed to the fallback address.")
        emailDeliveryService.deliverEmail(allowlistFallbackAddress, LetterTeamKeyFallbackEmail(letter, recipientAddress))
    }
}
