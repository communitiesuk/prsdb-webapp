package uk.gov.communities.prsdb.webapp.config.filters

import jakarta.servlet.FilterChain
import jakarta.servlet.ServletOutputStream
import jakarta.servlet.WriteListener
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.servlet.http.HttpServletResponseWrapper
import org.springframework.http.HttpHeaders
import org.springframework.web.filter.OncePerRequestFilter
import java.io.PrintWriter
import java.io.Writer

class RedirectOnlyFilter : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val uncommittableResponse = UncommittableEmptyResponseWrapper(response)
        try {
            filterChain.doFilter(request, uncommittableResponse)
        } catch (exception: Exception) {
            logger.error("Exception handling ${request.method} ${request.requestURI}", exception)
        }

        if (!uncommittableResponse.isRedirect()) {
            val errorStatus = uncommittableResponse.status.takeIf { it >= 400 } ?: HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            response.reset()
            // Not sendError, as the error page would use the session
            response.status = errorStatus
        }
    }

    // Sets errors as plain statuses and discards the body, so the response isn't committed and can still be replaced
    private class UncommittableEmptyResponseWrapper(
        response: HttpServletResponse,
    ) : HttpServletResponseWrapper(response) {
        fun isRedirect(): Boolean = status in 300..399 && getHeader(HttpHeaders.LOCATION) != null

        override fun sendError(statusCode: Int) {
            status = statusCode
        }

        override fun sendError(
            statusCode: Int,
            message: String?,
        ) {
            status = statusCode
        }

        override fun getOutputStream(): ServletOutputStream = DiscardingServletOutputStream

        override fun getWriter(): PrintWriter = PrintWriter(Writer.nullWriter())

        override fun flushBuffer() {}
    }

    private object DiscardingServletOutputStream : ServletOutputStream() {
        override fun write(byte: Int) {}

        override fun isReady(): Boolean = true

        override fun setWriteListener(writeListener: WriteListener?) {}
    }
}
