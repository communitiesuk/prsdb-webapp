package uk.gov.communities.prsdb.webapp.config.security

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.springframework.core.NestedExceptionUtils
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.oidc.OidcIdToken
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.time.Instant

class UserServiceFactoryTests {
    @Test
    fun `created user service stops waiting for the user info endpoint after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val userService =
                UserServiceFactory.create(
                    { emptyList() },
                    ExternalHttpClientConfig().apply {
                        connectTimeout = Duration.ofSeconds(1)
                        readTimeout = Duration.ofMillis(100)
                    },
                )
            val userRequest = oidcUserRequest("http://127.0.0.1:${unresponsiveServer.localPort}/userinfo")

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(OAuth2AuthenticationException::class.java) {
                        userService.loadUser(userRequest)
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
        }
    }

    private fun oidcUserRequest(userInfoUri: String): OidcUserRequest {
        val clientRegistration =
            ClientRegistration
                .withRegistrationId("one-login")
                .clientId("client-id")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .authorizationUri("http://localhost/authorize")
                .tokenUri("http://localhost/token")
                .userInfoUri(userInfoUri)
                .userNameAttributeName("sub")
                .scope("openid", "email")
                .build()
        val issuedAt = Instant.now()
        val expiresAt = issuedAt.plusSeconds(60)
        val accessToken =
            OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "access-token", issuedAt, expiresAt, setOf("openid", "email"))
        val idToken =
            OidcIdToken
                .withTokenValue("id-token")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject("subject-id")
                .build()
        return OidcUserRequest(clientRegistration, accessToken, idToken)
    }
}
