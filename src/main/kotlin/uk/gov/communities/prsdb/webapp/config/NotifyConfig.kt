package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import uk.gov.service.notify.NotificationClient
import uk.gov.service.notify.TimeoutNotificationClient

@Configuration
class NotifyConfig(
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Value("\${notify.api-key}")
    lateinit var apiKey: String

    @Bean
    fun notificationClient(): NotificationClient =
        TimeoutNotificationClient(apiKey, externalHttpClientConfig.connectTimeout, externalHttpClientConfig.readTimeout)
}
