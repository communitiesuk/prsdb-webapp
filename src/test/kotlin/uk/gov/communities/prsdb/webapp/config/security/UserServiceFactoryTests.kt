package uk.gov.communities.prsdb.webapp.config.security

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.core.NestedExceptionUtils
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.oidc.OidcIdToken
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import uk.gov.communities.prsdb.webapp.constants.INTERNAL_ACCESS_REGISTRATION_ID
import uk.gov.communities.prsdb.webapp.constants.ONE_LOGIN_REGISTRATION_ID
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.time.Instant
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserServiceFactoryTests {
    @Test
    fun `created user service grants roles when the user signed in through the expected registration`() {
        // Arrange
        val userService =
            UserServiceFactory.create({ listOf(ROLE) }, httpClientConfig(), requiredRegistrationId = INTERNAL_ACCESS_REGISTRATION_ID)

        // Act
        val user = userService.loadUser(oidcUserRequest(registrationId = INTERNAL_ACCESS_REGISTRATION_ID))!!

        // Assert
        assertTrue(user.authorities.contains(SimpleGrantedAuthority(ROLE)))
    }

    @Test
    fun `created user service grants no roles when the user signed in through a different registration`() {
        // Arrange
        val roleIssuer: (String) -> List<String> = mock()
        whenever(roleIssuer.invoke(SUBJECT_ID)).thenReturn(listOf(ROLE))
        val userService =
            UserServiceFactory.create(roleIssuer, httpClientConfig(), requiredRegistrationId = INTERNAL_ACCESS_REGISTRATION_ID)

        // Act
        val user = userService.loadUser(oidcUserRequest(registrationId = ONE_LOGIN_REGISTRATION_ID))!!

        // Assert
        assertFalse(user.authorities.contains(SimpleGrantedAuthority(ROLE)))
        verify(roleIssuer, never()).invoke(SUBJECT_ID)
    }

    @Test
    fun `created user service grants roles to any registration when no registration is required`() {
        // Arrange
        val userService = UserServiceFactory.create({ listOf(ROLE) }, httpClientConfig())

        // Act
        val user = userService.loadUser(oidcUserRequest(registrationId = ONE_LOGIN_REGISTRATION_ID))!!

        // Assert
        assertTrue(user.authorities.contains(SimpleGrantedAuthority(ROLE)))
    }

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
            val userRequest = oidcUserRequest(userInfoUri = "http://127.0.0.1:${unresponsiveServer.localPort}/userinfo")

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

    // Without a userInfoUri the user service builds the user from the ID token alone, without calling the endpoint
    private fun oidcUserRequest(
        userInfoUri: String? = null,
        registrationId: String = ONE_LOGIN_REGISTRATION_ID,
    ): OidcUserRequest {
        val clientRegistration =
            ClientRegistration
                .withRegistrationId(registrationId)
                .clientId("client-id")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/$registrationId")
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
                .subject(SUBJECT_ID)
                .build()
        return OidcUserRequest(clientRegistration, accessToken, idToken)
    }

    private fun httpClientConfig() =
        ExternalHttpClientConfig().apply {
            connectTimeout = Duration.ofSeconds(1)
            readTimeout = Duration.ofSeconds(1)
        }

    companion object {
        private const val SUBJECT_ID = "subject-id"
        private const val ROLE = "ROLE_TEST"
    }
}
