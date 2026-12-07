package uk.gov.communities.prsdb.webapp.config.security

import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.oidc.OidcIdToken
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
import uk.gov.communities.prsdb.webapp.constants.INTERNAL_ACCESS_REGISTRATION_ID
import uk.gov.communities.prsdb.webapp.constants.ONE_LOGIN_REGISTRATION_ID
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RegistrationIdFilteringSecurityContextRepositoryTests {
    private val repository =
        RegistrationIdFilteringSecurityContextRepository(HttpSessionSecurityContextRepository(), INTERNAL_ACCESS_REGISTRATION_ID)

    @Test
    fun `loadDeferredContext returns the stored authentication when it is from the expected registration`() {
        // Arrange
        val authentication = createOAuth2AuthenticationToken(INTERNAL_ACCESS_REGISTRATION_ID)
        val request = requestWithStoredAuthentication(authentication)

        // Act
        val deferredContext = repository.loadDeferredContext(request)

        // Assert
        assertEquals(authentication, deferredContext.get().authentication)
    }

    @Test
    fun `loadDeferredContext returns an empty context when the stored authentication is from another registration`() {
        // Arrange
        val request = requestWithStoredAuthentication(createOAuth2AuthenticationToken(ONE_LOGIN_REGISTRATION_ID))

        // Act
        val deferredContext = repository.loadDeferredContext(request)

        // Assert
        assertNull(deferredContext.get().authentication)
        assertTrue(deferredContext.isGenerated)
    }

    @Test
    fun `loadDeferredContext returns an empty context when the stored authentication is not an OAuth2 authentication token`() {
        // Arrange
        val request = requestWithStoredAuthentication(UsernamePasswordAuthenticationToken("user", "password", emptyList()))

        // Act
        val deferredContext = repository.loadDeferredContext(request)

        // Assert
        assertNull(deferredContext.get().authentication)
        assertTrue(deferredContext.isGenerated)
    }

    private fun requestWithStoredAuthentication(authentication: Authentication): MockHttpServletRequest {
        val request = MockHttpServletRequest()
        request.session!!.setAttribute(SPRING_SECURITY_CONTEXT_KEY, SecurityContextImpl(authentication))
        return request
    }

    private fun createOAuth2AuthenticationToken(registrationId: String): OAuth2AuthenticationToken {
        val idToken =
            OidcIdToken
                .withTokenValue("mock-token")
                .subject("mock-user")
                .issuer("http://localhost")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build()
        return OAuth2AuthenticationToken(DefaultOidcUser(emptyList(), idToken), emptyList(), registrationId)
    }
}
