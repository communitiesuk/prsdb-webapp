package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.ClientHttpRequestFactory
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.http.converter.FormHttpMessageConverter
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Duration

@Configuration
class ExternalHttpClientConfig {
    @Value("\${external-http-client.connect-timeout}")
    lateinit var connectTimeout: Duration

    @Value("\${external-http-client.read-timeout}")
    lateinit var readTimeout: Duration

    fun createHttpClient(): HttpClient = HttpClient.newBuilder().connectTimeout(connectTimeout).build()

    fun createRequestFactory(): JdkClientHttpRequestFactory =
        JdkClientHttpRequestFactory(createHttpClient()).apply {
            setReadTimeout(readTimeout)
        }

    // Matches the RestClient that Spring Security's token response clients create by default, but with our timeouts
    fun createOAuth2TokenRestClient(requestFactory: ClientHttpRequestFactory = createRequestFactory()): RestClient =
        RestClient
            .builder()
            .requestFactory(requestFactory)
            .configureMessageConverters { converters ->
                converters.addCustomConverter(FormHttpMessageConverter())
                converters.addCustomConverter(OAuth2AccessTokenResponseHttpMessageConverter())
            }.defaultStatusHandler(OAuth2ErrorResponseErrorHandler())
            .build()
}
