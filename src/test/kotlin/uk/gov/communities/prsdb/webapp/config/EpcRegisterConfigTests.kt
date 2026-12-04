package uk.gov.communities.prsdb.webapp.config

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.mockito.kotlin.mock
import org.springframework.core.NestedExceptionUtils
import org.springframework.security.oauth2.client.endpoint.OAuth2ClientCredentialsGrantRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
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
