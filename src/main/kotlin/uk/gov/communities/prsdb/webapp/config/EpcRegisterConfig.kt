package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Lazy
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient
import org.springframework.security.oauth2.client.endpoint.OAuth2ClientCredentialsGrantRequest
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient
import org.springframework.web.client.RestClient
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
class EpcRegisterConfig(
    // Lazy because Spring Security builds this manager using the token response client bean defined below
    @Lazy private val authorizedClientManager: OAuth2AuthorizedClientManager,
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Value("\${epc.base-url}")
    lateinit var baseUrl: String

    // Spring Security uses this bean to get the EPC Register access token in the default OAuth2AuthorizedClientManager
    @Bean
    fun clientCredentialsTokenResponseClient(): OAuth2AccessTokenResponseClient<OAuth2ClientCredentialsGrantRequest> =
        RestClientClientCredentialsTokenResponseClient().apply {
            setRestClient(externalHttpClientConfig.createOAuth2TokenRestClient())
        }

    @Bean("epc-client")
    fun epcWebClient(): RestClient =
        RestClient
            .builder()
            .requestFactory(externalHttpClientConfig.createRequestFactory())
            .bufferContent { _, _ -> true }
            .requestInterceptor { request, body, execution ->
                val authRequest =
                    OAuth2AuthorizeRequest
                        .withClientRegistrationId("epc-register")
                        .principal("epc-register")
                        .build()

                val authorizedClient = authorizedClientManager.authorize(authRequest)
                val token = authorizedClient?.accessToken?.tokenValue ?: ""

                request.headers.setBearerAuth(token)
                execution.execute(request, body)
            }.baseUrl(baseUrl)
            .build()
}
