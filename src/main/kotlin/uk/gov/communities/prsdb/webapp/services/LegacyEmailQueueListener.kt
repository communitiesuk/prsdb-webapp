package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.annotation.SqsListener
import kotlinx.serialization.json.Json
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.config.NotificationQueueListenerConfig.Companion.NOTIFICATION_QUEUE_LISTENER_CONTAINER_FACTORY
import uk.gov.communities.prsdb.webapp.config.NotificationQueueListenerConfig.Companion.NOTIFICATION_QUEUE_LISTENER_PROFILES
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail

/**
 * Drains the email queue that notifications were sent to before the notification queue replaced it.
 * Only emails were sent on that queue, without a type discriminator, so they're decoded as QueuedEmail directly.
 *
 * TODO PDJB-2551: Remove this
 */
@Service
@Profile(NOTIFICATION_QUEUE_LISTENER_PROFILES)
@ConditionalOnExpression("!'\${legacy-email-queue.name:}'.isBlank()")
class LegacyEmailQueueListener(
    private val notificationQueueListener: NotificationQueueListener,
) {
    @SqsListener(queueNames = ["\${legacy-email-queue.name}"], factory = NOTIFICATION_QUEUE_LISTENER_CONTAINER_FACTORY)
    fun receiveEmail(payload: String) = notificationQueueListener.deliverNotification(Json.decodeFromString<QueuedEmail>(payload))
}
