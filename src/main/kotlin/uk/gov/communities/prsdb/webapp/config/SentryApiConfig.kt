package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.web.client.RestClient
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
class SentryApiConfig(
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Value("\${sentry.base-url}")
    lateinit var baseUrl: String

    @Value("\${sentry.api-token}")
    lateinit var apiToken: String

    @Bean("sentry-client")
    fun sentryClient(): RestClient =
        RestClient
            .builder()
            .baseUrl(baseUrl)
            .requestFactory(externalHttpClientConfig.createRequestFactory())
            .requestInterceptor { request, body, execution ->
                request.headers.setBearerAuth(apiToken)
                execution.execute(request, body)
            }.build()
}
