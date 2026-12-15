package uk.gov.communities.prsdb.webapp.controllers

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import software.amazon.awssdk.core.exception.SdkException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.ROLE_SYSTEM_OPERATOR_ADMIN
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.services.SystemHealthService

@PrsdbController
@PreAuthorize("hasAuthority('$ROLE_SYSTEM_OPERATOR_ADMIN')")
@RequestMapping(SystemHealthController.SYSTEM_HEALTH_URL)
class SystemHealthController(
    private val service: SystemHealthService,
) {
    @GetMapping
    fun page(model: Model): String {
        model.addAttribute("backUrl", SYSTEM_OPERATOR_DASHBOARD_URL)
        model.addAttribute("hoursOptions", hoursOptions)
        populateGrid(model, 3)
        return "systemHealth"
    }

    @GetMapping("/grid")
    fun grid(
        model: Model,
        @RequestParam(defaultValue = "3") hours: Int,
    ): String {
        if (hours !in hoursOptions) throw ResponseStatusException(HttpStatus.BAD_REQUEST)
        populateGrid(model, hours, isRefresh = true)
        return "systemHealth :: grid"
    }

    private fun populateGrid(
        model: Model,
        hours: Int,
        isRefresh: Boolean = false,
    ) {
        val widgets =
            try {
                service.getDashboardWidgets(hours)
            } catch (exception: SdkException) {
                logger.warn("Unable to load the system health dashboard from CloudWatch", exception)
                if (isRefresh) throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, null, exception)
                emptyList()
            }
        model.addAttribute("healthUrl", SYSTEM_HEALTH_URL)
        model.addAttribute("widgets", widgets)
        model.addAttribute("lastUpdated", widgets.mapNotNull { it.fetchedAt }.maxOrNull())
    }

    @GetMapping("/images/{id:[a-f0-9]{64}}", produces = [MediaType.IMAGE_PNG_VALUE])
    fun image(
        @PathVariable id: String,
    ): ResponseEntity<ByteArray> = ResponseEntity.ofNullable(service.getCachedWidgetImage(id))

    companion object {
        private val logger = LoggerFactory.getLogger(SystemHealthController::class.java)
        const val SYSTEM_HEALTH_URL = "/$SYSTEM_OPERATOR_PATH_SEGMENT/system-health"
        private val hoursOptions = listOf(1, 3, 6, 12, 24)
    }
}
