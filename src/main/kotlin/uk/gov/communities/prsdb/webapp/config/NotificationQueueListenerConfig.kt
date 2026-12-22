package uk.gov.communities.prsdb.webapp.config

import io.awspring.cloud.sqs.config.SqsMessageListenerContainerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import software.amazon.awssdk.services.sqs.SqsAsyncClient
import uk.gov.communities.prsdb.webapp.exceptions.PersistentEmailSendException
import uk.gov.communities.prsdb.webapp.exceptions.PersistentLetterSendException

@Configuration
@Profile(NotificationQueueListenerConfig.NOTIFICATION_QUEUE_LISTENER_PROFILES)
class NotificationQueueListenerConfig {
    @Bean(NOTIFICATION_QUEUE_LISTENER_CONTAINER_FACTORY)
    fun notificationQueueListenerContainerFactory(
        sqsAsyncClient: SqsAsyncClient,
        @Value("\${notification-queue.listener.auto-startup}") autoStartup: Boolean,
        @Value("\${notification-queue.listener.max-concurrent-messages}") maxConcurrentMessages: Int,
        @Value("\${notification-queue.listener.initial-visibility-timeout-seconds}") initialVisibilityTimeoutSeconds: Int,
        @Value("\${notification-queue.listener.visibility-timeout-multiplier}") visibilityTimeoutMultiplier: Double,
        @Value("\${notification-queue.listener.max-visibility-timeout-seconds}") maxVisibilityTimeoutSeconds: Int,
    ): SqsMessageListenerContainerFactory<Any> =
        buildQueueListenerContainerFactory(
            sqsAsyncClient,
            QueueListenerSettings(
                autoStartup = autoStartup,
                maxConcurrentMessages = maxConcurrentMessages,
                initialVisibilityTimeoutSeconds = initialVisibilityTimeoutSeconds,
                visibilityTimeoutMultiplier = visibilityTimeoutMultiplier,
                maxVisibilityTimeoutSeconds = maxVisibilityTimeoutSeconds,
            ),
            persistentFailureTypes =
                setOf(
                    PersistentEmailSendException::class,
                    PersistentLetterSendException::class,
                    IllegalArgumentException::class,
                ),
        )

    companion object {
        // TODO PDJB-2551: Remove the email-worker alias once every environment's async worker uses notification-worker.
        // PDJB-2558 should be the ticket to move infra to starting notification-worker tasks. Check that this is on prod.
        const val NOTIFICATION_QUEUE_LISTENER_PROFILES = "notification-worker | email-worker | (local & !web-server-deactivated)"
        const val NOTIFICATION_QUEUE_LISTENER_CONTAINER_FACTORY = "notificationQueueListenerContainerFactory"
    }
}
