package uk.gov.communities.prsdb.webapp.config.filters

import jakarta.servlet.DispatcherType
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import uk.gov.communities.prsdb.webapp.config.security.ContentSecurityPolicy
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.PERMISSIONS_POLICY_DIRECTIVES
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ErrorDispatchHeaderWriterFilterTests {
    private val contentSecurityPolicy = ContentSecurityPolicy("https://quarantine-bucket.s3.eu-west-2.amazonaws.com")
    private val filter = ErrorDispatchHeaderWriterFilter(contentSecurityPolicy)
    private var chainInvoked = false
    private val chain = FilterChain { _, _ -> chainInvoked = true }

    @Test
    fun `doFilter writes the security headers on an error dispatch`() {
        // Arrange
        val request = MockHttpServletRequest("GET", "/error").apply { dispatcherType = DispatcherType.ERROR }
        val response = MockHttpServletResponse()

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertTrue(chainInvoked)
        assertEquals(contentSecurityPolicy.directives, response.getHeader("Content-Security-Policy"))
        assertEquals(PERMISSIONS_POLICY_DIRECTIVES, response.getHeader("Permissions-Policy"))
        assertEquals("no-cache, no-store, max-age=0, must-revalidate", response.getHeader("Cache-Control"))
        assertEquals("DENY", response.getHeader("X-Frame-Options"))
        assertEquals("nosniff", response.getHeader("X-Content-Type-Options"))
        assertEquals("same-origin", response.getHeader("Cross-Origin-Opener-Policy"))
        assertEquals("same-origin", response.getHeader("Cross-Origin-Resource-Policy"))
    }

    @Test
    fun `doFilter does not write headers on a request dispatch`() {
        // Arrange
        val request = MockHttpServletRequest("GET", "/cookies").apply { dispatcherType = DispatcherType.REQUEST }
        val response = MockHttpServletResponse()

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertTrue(chainInvoked)
        assertNull(response.getHeader("Content-Security-Policy"))
        assertNull(response.getHeader("Permissions-Policy"))
        assertNull(response.getHeader("Cache-Control"))
    }

    @Test
    fun `doFilter does not overwrite security headers already set on an error dispatch`() {
        // Arrange
        val request = MockHttpServletRequest("GET", "/error").apply { dispatcherType = DispatcherType.ERROR }
        val response = MockHttpServletResponse().apply { setHeader("Content-Security-Policy", EXISTING_CSP) }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertEquals(EXISTING_CSP, response.getHeader("Content-Security-Policy"))
    }

    companion object {
        private const val EXISTING_CSP = "default-src 'self'; script-src 'self' 'nonce-existing';"
    }
}
