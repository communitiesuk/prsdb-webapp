package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.WebUtils
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService

@PrsdbWebService
class FileUploadCookieService(
    private val tokenCookieService: TokenCookieService,
    private val request: HttpServletRequest,
    private val response: HttpServletResponse,
) {
    fun addFileUploadCookieToResponse(): String {
        val cookie = tokenCookieService.createCookieForValue(FILE_UPLOAD_COOKIE_NAME, request.requestURI)
        response.addCookie(cookie)
        return cookie.value
    }

    fun getTokenFromRequestOrNull(): String? = WebUtils.getCookie(request, FILE_UPLOAD_COOKIE_NAME)?.value

    // TODO PDJB-2537: Remove this when the PRESIGNED_POST_UPLOADS flag is removed
    fun validateAndUseToken(token: String) {
        if (tokenCookieService.isTokenForCookieValue(token, request.requestURI)) {
            tokenCookieService.useToken(token)
        } else {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid upload token")
        }
    }

    fun useTokenIfValid(token: String): Boolean {
        if (!tokenCookieService.isTokenForCookieValue(token, request.requestURI)) {
            return false
        }
        tokenCookieService.useToken(token)
        return true
    }

    companion object {
        const val FILE_UPLOAD_COOKIE_NAME = "file-upload-cookie"
    }
}
