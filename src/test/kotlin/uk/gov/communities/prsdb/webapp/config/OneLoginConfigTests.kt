package uk.gov.communities.prsdb.webapp.config

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.springframework.core.NestedExceptionUtils
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse
import org.springframework.web.client.ResourceAccessException
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration

class OneLoginConfigTests {
    @Test
    fun `oneloginAuthorizationCodeTokenResponseClient stops waiting for a token after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val tokenResponseClient = createConfig().oneloginAuthorizationCodeTokenResponseClient()
            val grantRequest = authorizationCodeGrantRequest("http://127.0.0.1:${unresponsiveServer.localPort}/token")

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(OAuth2AuthorizationException::class.java) {
                        tokenResponseClient.getTokenResponse(grantRequest)
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
        }
    }

    @Test
    fun `oneLoginIdTokenDecoderFactory stops waiting for the DID document after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val decoderFactory =
                createConfig()
                    .apply { didUri = "http://127.0.0.1:${unresponsiveServer.localPort}/.well-known/did.json" }
                    .oneLoginIdTokenDecoderFactory()

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(ResourceAccessException::class.java) {
                        decoderFactory.createDecoder(Unit)
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, exception.cause)
        }
    }

    private fun createConfig() =
        OneLoginConfig(
            ExternalHttpClientConfig().apply {
                connectTimeout = Duration.ofSeconds(1)
                readTimeout = Duration.ofMillis(100)
            },
        )

    private fun authorizationCodeGrantRequest(tokenUri: String): OAuth2AuthorizationCodeGrantRequest {
        val clientRegistration =
            ClientRegistration
                .withRegistrationId("one-login")
                .clientId("client-id")
                .clientSecret("client-secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .authorizationUri("http://localhost/authorize")
                .tokenUri(tokenUri)
                .build()
        val authorizationRequest =
            OAuth2AuthorizationRequest
                .authorizationCode()
                .clientId("client-id")
                .authorizationUri("http://localhost/authorize")
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .state("state")
                .build()
        val authorizationResponse =
            OAuth2AuthorizationResponse
                .success("code")
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .state("state")
                .build()
        return OAuth2AuthorizationCodeGrantRequest(
            clientRegistration,
            OAuth2AuthorizationExchange(authorizationRequest, authorizationResponse),
        )
    }
}
