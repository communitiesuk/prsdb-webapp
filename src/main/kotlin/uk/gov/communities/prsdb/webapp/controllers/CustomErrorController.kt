package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.RequestDispatcher
import jakarta.servlet.http.HttpServletRequest
import org.springframework.boot.webmvc.error.ErrorController
import org.springframework.http.HttpStatus
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.CYA_ERROR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.ERROR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.FILE_TOO_LARGE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.NOTIFY_ALLOWLIST_ERROR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.UPDATE_CONFLICT_ERROR_PATH_SEGMENT

@PrsdbController
@RequestMapping(ERROR_PATH_SEGMENT)
class CustomErrorController : ErrorController {
    // TODO PDJB-2537: Remove this page, and the prsdb-infra WAF rules that redirect to it, when the PRESIGNED_POST_UPLOADS flag is removed
    @GetMapping(FILE_TOO_LARGE_PATH_SEGMENT)
    fun fileTooLargeErrorPage() = "error/fileTooLarge"

    // We are sending CYA page 'data has changed' errors to this endpoint
    // so that we can track how often this error is occurring
    @GetMapping("/$CYA_ERROR_PATH_SEGMENT")
    fun cyaErrorPage(): String = "error/500"

    // We are sending conflict on update errors to this endpoint
    // so that we can track how often this error is occurring
    @GetMapping("/$UPDATE_CONFLICT_ERROR_PATH_SEGMENT")
    fun updateConflictErrorPage(): String = "error/500"

    @GetMapping("/$NOTIFY_ALLOWLIST_ERROR_PATH_SEGMENT")
    fun notifyAllowlistErrorPage(): String = "error/notifyAllowlist"

    @RequestMapping
    fun handleError(
        request: HttpServletRequest,
        model: Model,
    ): String {
        val status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE)
        val statusCode = status?.toString()?.toInt()
        return when (statusCode) {
            HttpStatus.NOT_FOUND.value() -> "error/404"
            HttpStatus.FORBIDDEN.value() -> "error/403"
            else -> "error/500"
        }
    }

    companion object {
        const val CYA_ERROR_ROUTE = "/$ERROR_PATH_SEGMENT/$CYA_ERROR_PATH_SEGMENT"
        const val FILE_TOO_LARGE_ERROR_ROUTE = "/$ERROR_PATH_SEGMENT/$FILE_TOO_LARGE_PATH_SEGMENT"
        const val UPDATE_CONFLICT_ERROR_ROUTE = "/$ERROR_PATH_SEGMENT/$UPDATE_CONFLICT_ERROR_PATH_SEGMENT"
        const val NOTIFY_ALLOWLIST_ERROR_ROUTE = "/$ERROR_PATH_SEGMENT/$NOTIFY_ALLOWLIST_ERROR_PATH_SEGMENT"
    }
}
