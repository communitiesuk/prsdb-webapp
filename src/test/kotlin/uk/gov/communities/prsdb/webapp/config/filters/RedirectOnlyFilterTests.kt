package uk.gov.communities.prsdb.webapp.config.filters

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.assertEquals

class RedirectOnlyFilterTests {
    private val filter = RedirectOnlyFilter()

    private val request = MockHttpServletRequest("POST", "/cross-site-entry/some-path")
    private val response = MockHttpServletResponse()

    // Would commit the response, so it couldn't be replaced, if it reached it
    private val bodyLargerThanBuffer = "a".repeat(response.bufferSize + 1)

    @Test
    fun `doFilter keeps a redirect`() {
        // Arrange
        val chain =
            FilterChain { _, chainResponse ->
                (chainResponse as HttpServletResponse).status = HttpServletResponse.SC_SEE_OTHER
                chainResponse.setHeader(HttpHeaders.LOCATION, DESTINATION)
            }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertEquals(HttpServletResponse.SC_SEE_OTHER, response.status)
        assertEquals(DESTINATION, response.getHeader(HttpHeaders.LOCATION))
    }

    @Test
    fun `doFilter replaces a page with a bodiless server error`() {
        // Arrange
        val chain =
            FilterChain { _, chainResponse ->
                chainResponse.writer.write(bodyLargerThanBuffer)
                chainResponse.flushBuffer()
            }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertBodilessError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR)
    }

    @Test
    fun `doFilter replaces a body written to the output stream with a bodiless server error`() {
        // Arrange
        val chain =
            FilterChain { _, chainResponse ->
                chainResponse.outputStream.write(bodyLargerThanBuffer.toByteArray())
                chainResponse.flushBuffer()
            }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertBodilessError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR)
    }

    @Test
    fun `doFilter keeps an error's status without the error page`() {
        // Arrange
        val chain = FilterChain { _, chainResponse -> (chainResponse as HttpServletResponse).sendError(HttpServletResponse.SC_NOT_FOUND) }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertBodilessError(HttpServletResponse.SC_NOT_FOUND)
    }

    @Test
    fun `doFilter replaces an exception with a bodiless server error`() {
        // Arrange
        val chain = FilterChain { _, _ -> throw IllegalStateException("Something went wrong") }

        // Act
        filter.doFilter(request, response, chain)

        // Assert
        assertBodilessError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR)
    }

    private fun assertBodilessError(status: Int) {
        assertEquals(status, response.status)
        assertEquals("", response.contentAsString)
    }

    companion object {
        private const val DESTINATION = "/some-path"
    }
}
