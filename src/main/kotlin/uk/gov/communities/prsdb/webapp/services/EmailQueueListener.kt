package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.annotation.SqsListener
import kotlinx.serialization.json.Json
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.config.EmailQueueListenerConfig.Companion.EMAIL_QUEUE_LISTENER_CONTAINER_FACTORY
import uk.gov.communities.prsdb.webapp.config.EmailQueueListenerConfig.Companion.EMAIL_QUEUE_LISTENER_PROFILES
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.exceptions.AdsUserSentinelEmailException
import uk.gov.communities.prsdb.webapp.exceptions.NotifyAllowlistException
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel

@Service
@Profile(EMAIL_QUEUE_LISTENER_PROFILES)
class EmailQueueListener(
    private val emailDeliveryService: EmailDeliveryService,
    @Value("\${notify.allowlist-fallback-address}") private val allowlistFallbackAddress: String,
) {
    @SqsListener(queueNames = ["\${email-queue.name}"], factory = EMAIL_QUEUE_LISTENER_CONTAINER_FACTORY)
    fun receiveEmail(payload: String) {
        val queuedEmail = Json.decodeFromString<QueuedEmail>(payload)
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
}
