package uk.gov.communities.prsdb.webapp.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.mockito.kotlin.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.core.NestedExceptionUtils
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager
import org.springframework.security.oauth2.client.endpoint.OAuth2ClientCredentialsGrantRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.client.ResourceAccessException
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration

class EpcRegisterConfigTests {
    @Test
    fun `epcWebClient stops waiting for the EPC Register to respond after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val client =
                createConfig(readTimeout = Duration.ofMillis(100))
                    .apply { baseUrl = "http://127.0.0.1:${unresponsiveServer.localPort}" }
                    .epcWebClient()

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(ResourceAccessException::class.java) {
                        client
                            .get()
                            .uri("/api/certificate")
                            .retrieve()
                            .toBodilessEntity()
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, exception.cause)
        }
    }

    @Test
    fun `clientCredentialsTokenResponseClient stops waiting for an access token after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val tokenResponseClient = createConfig(readTimeout = Duration.ofMillis(100)).clientCredentialsTokenResponseClient()
            val clientRegistration =
                ClientRegistration
                    .withRegistrationId("epc-register")
                    .clientId("client-id")
                    .clientSecret("client-secret")
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .tokenUri("http://127.0.0.1:${unresponsiveServer.localPort}/token")
                    .build()

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(OAuth2AuthorizationException::class.java) {
                        tokenResponseClient.getTokenResponse(OAuth2ClientCredentialsGrantRequest(clientRegistration))
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
        }
    }

    private fun createConfig(readTimeout: Duration) =
        EpcRegisterConfig(
            mock(),
            ExternalHttpClientConfig().apply {
                connectTimeout = Duration.ofSeconds(1)
                this.readTimeout = readTimeout
            },
        )
}

@SpringBootTest(
    classes = [EpcSecurityContextTests.SecurityTestConfig::class, ExternalHttpClientConfig::class, EpcRegisterConfig::class],
    properties = [
        "epc.base-url=http://localhost",
        "external-http-client.connect-timeout=1s",
        "external-http-client.read-timeout=100ms",
    ],
)
class EpcSecurityContextTests {
    @Autowired
    lateinit var manager: OAuth2AuthorizedClientManager

    @Test
    fun `spring authorized client manager uses the configured timeout for EPC token requests`() {
        val request =
            OAuth2AuthorizeRequest
                .withClientRegistrationId("epc-register")
                .principal("epc-register")
                .attribute(HttpServletRequest::class.java.name, MockHttpServletRequest())
                .attribute(HttpServletResponse::class.java.name, MockHttpServletResponse())
                .build()

        val exception =
            assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                assertThrows(OAuth2AuthorizationException::class.java) { manager.authorize(request) }
            }

        assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    class SecurityTestConfig {
        @Bean
        fun clientRegistrationRepository(
            @Value("\${test.epc-token-uri}") tokenUri: String,
        ): ClientRegistrationRepository =
            InMemoryClientRegistrationRepository(
                ClientRegistration
                    .withRegistrationId("epc-register")
                    .clientId("client-id")
                    .clientSecret("client-secret")
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .tokenUri(tokenUri)
                    .build(),
            )

        @Bean
        fun authorizedClientRepository(): OAuth2AuthorizedClientRepository = HttpSessionOAuth2AuthorizedClientRepository()
    }

    companion object {
        private val unresponsiveServer = ServerSocket(0)

        @JvmStatic
        @DynamicPropertySource
        fun tokenEndpoint(registry: DynamicPropertyRegistry) {
            registry.add("test.epc-token-uri") { "http://127.0.0.1:${unresponsiveServer.localPort}/token" }
        }

        @JvmStatic
        @AfterAll
        fun closeServer() {
            unresponsiveServer.close()
        }
    }
}
