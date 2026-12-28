package uk.gov.communities.prsdb.webapp.config.filters

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.apache.commons.fileupload2.core.FileItemInputIterator
import org.apache.commons.fileupload2.core.FileUploadSizeException
import org.apache.commons.fileupload2.core.MultipartInput
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload
import org.springframework.http.HttpStatus
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.helpers.MaximumLengthInputStream.Companion.withMaxLength
import java.io.InputStream

// TODO PDJB-2537: Remove this when the PRESIGNED_POST_UPLOADS flag is removed
class MultipartFormDataFilter(
    private val tokenRepository: CsrfTokenRepository,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain,
    ) {
        if (JakartaServletFileUpload.isMultipartContent(request)) {
            doFilterOnMultipartRequest(request, response, chain)
        } else {
            chain.doFilter(request, response)
        }
    }

    private fun doFilterOnMultipartRequest(
        multipartRequest: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain,
    ) {
        try {
            val upload = JakartaServletFileUpload()
            val multipartItemIterator = upload.getItemIterator(multipartRequest)
            multipartRequest.setAttribute(ITERATOR_ATTRIBUTE, multipartItemIterator)

            val tokenDetails = getCsrfTokenDetails(multipartRequest, response, multipartItemIterator)

            chain.doFilter(CsrfProvidingRequestWrapper(multipartRequest, tokenDetails), response)
        } catch (ex: Exception) {
            // Note later filters in the chain will parse the stream further (we just check the CSRF part here)
            // So the error may be thrown by getCsrfTokenDetails, or later filters/controller code that will bubble up here
            if (!isCausedByInvalidMultipartStream(ex) || response.isCommitted) throw ex
            response.sendError(HttpServletResponse.SC_BAD_REQUEST)
            println("Malformed MultipartFormData: ${ex.message}")
        }
    }

    private fun isCausedByInvalidMultipartStream(ex: Throwable): Boolean =
        generateSequence(ex) { it.cause }
            .any { it is MultipartInput.MalformedStreamException || it is FileUploadSizeException || it is LargeCsrfTokenException }

    private fun getCsrfTokenDetails(
        multipartRequest: HttpServletRequest,
        response: HttpServletResponse,
        multipartItemIterator: FileItemInputIterator,
    ): ParameterCsrfTokenDetails {
        if (!multipartItemIterator.hasNext()) {
            throw PrsdbWebException("Must have CSRF as first item on forms")
        }

        val csrfParameterName = getCsrfParameterName(multipartRequest, response)

        val csrfItem = multipartItemIterator.next()

        if (!csrfItem.isFormField || csrfItem.fieldName != csrfParameterName) {
            throw PrsdbWebException("Must have CSRF as first item on forms")
        }

        val inputStream = csrfItem.inputStream
        val rawToken =
            try {
                inputStream.withMaxLength(MAX_CSRF_TOKEN_LENGTH).reader().readText()
            } catch (_: PrsdbWebException) {
                // A normal close() reads and discards the rest of the part, which could be arbitrarily large,
                // so close the whole request stream instead
                inputStream.closeMultipartRequestStream()
                throw LargeCsrfTokenException()
            }
        inputStream.close()
        return ParameterCsrfTokenDetails(csrfParameterName, rawToken)
    }

    private fun getCsrfParameterName(
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): String {
        val deferredCsrfToken = tokenRepository.loadDeferredToken(request, response)
        val csrfToken = deferredCsrfToken.get()
        return csrfToken.parameterName
    }

    private fun InputStream.closeMultipartRequestStream() {
        (this as? MultipartInput.ItemInputStream)?.close(true)
    }

    class CsrfProvidingRequestWrapper(
        private val request: HttpServletRequest,
        private val csrfToken: ParameterCsrfTokenDetails,
    ) : HttpServletRequest by request {
        override fun getParameter(p0: String?): String? =
            if (p0 == csrfToken.parameterName) {
                csrfToken.token
            } else {
                request?.getParameter(p0)
            }
    }

    class ParameterCsrfTokenDetails(
        val parameterName: String,
        val token: String,
    )

    class LargeCsrfTokenException :
        ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "CSRF token is longer than $MAX_CSRF_TOKEN_LENGTH characters",
        )

    companion object {
        const val ITERATOR_ATTRIBUTE = "multipartItemIterator"

        // Spring's masked CSRF tokens are around 100 characters, so this leaves plenty of headroom
        const val MAX_CSRF_TOKEN_LENGTH = 1024L
    }
}
