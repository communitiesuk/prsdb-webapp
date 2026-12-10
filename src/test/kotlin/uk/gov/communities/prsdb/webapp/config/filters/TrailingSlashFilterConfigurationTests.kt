package uk.gov.communities.prsdb.webapp.config.filters

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrailingSlashFilterConfigurationTests {
    private val filter = TrailingSlashFilterConfiguration().trailingSlashFilter()

    private val response = MockHttpServletResponse()

    private var requestUriReachingChain: String? = null
    private val chain = FilterChain { chainRequest, _ -> requestUriReachingChain = (chainRequest as HttpServletRequest).requestURI }

    @Test
    fun `trailingSlashFilter redirects a path with a trailing slash to the path without it`() {
        // Arrange
        val request = MockHttpServletRequest("GET", "/some-path/").apply { queryString = "a=b" }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertEquals(HttpStatus.PERMANENT_REDIRECT.value(), response.status)
        assertEquals("/some-path?a=b", response.getHeader(HttpHeaders.LOCATION))
        assertNull(requestUriReachingChain)
    }

    @Test
    fun `trailingSlashFilter trims the trailing slash from a local API stub path without redirecting`() {
        // Arrange
        val request = MockHttpServletRequest("GET", "/local/some-api/some-path/")

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertEquals(HttpStatus.OK.value(), response.status)
        assertNull(response.getHeader(HttpHeaders.LOCATION))
        assertEquals("/local/some-api/some-path", requestUriReachingChain)
    }
}
