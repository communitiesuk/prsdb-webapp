package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.env.Environment
import org.springframework.core.env.Profiles
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.HEALTHCHECK_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.HealthCheckController.Companion.HEALTHCHECK_ROUTE

@PrsdbController
@RequestMapping(HEALTHCHECK_ROUTE)
class HealthCheckController(
    private val environment: Environment,
) {
    @GetMapping
    fun healthCheck(response: HttpServletResponse) {
        // Omitted in maintenance mode so the uptime monitor counts planned maintenance as downtime
        if (!environment.acceptsProfiles(Profiles.of("maintenance-mode"))) {
            response.setHeader(HEALTHCHECK_HEADER_NAME, HEALTHCHECK_HEADER_VALUE)
        }
        response.status = HttpServletResponse.SC_OK
    }

    companion object {
        const val HEALTHCHECK_ROUTE = "/$HEALTHCHECK_PATH_SEGMENT"
        const val HEALTHCHECK_HEADER_NAME = "PRSDB-Healthcheck"
        const val HEALTHCHECK_HEADER_VALUE = "alive"
    }
}
