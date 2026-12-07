package uk.gov.communities.prsdb.webapp.config.interceptors

import jakarta.servlet.RequestDispatcher
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.ModelAndView
import org.springframework.web.servlet.view.RedirectView
import org.springframework.web.util.UriUtils
import uk.gov.communities.prsdb.webapp.controllers.LettingAgentPropertyDetailsController.Companion.LETTING_AGENT_PROPERTY_DETAILS_ROUTE
import java.net.URI
import java.net.URISyntaxException
import java.nio.charset.StandardCharsets

class PlausibleInterceptor : HandlerInterceptor {
    override fun postHandle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
        modelAndView: ModelAndView?,
    ) {
        if (modelAndView == null) return
        if (modelAndView.view is RedirectView ||
            modelAndView.viewName?.startsWith("redirect:") == true ||
            modelAndView.viewName?.startsWith("forward:") == true
        ) {
            return
        }

        // A letting agent access token grants access to a property record, so it must not be sent to Plausible
        modelAndView.modelMap.addAttribute(CURRENT_URL_ATTR, redactLettingAgentToken(resolveCurrentUrl(request)))
        modelAndView.modelMap.addAttribute(REFERRER_ATTR, redactLettingAgentToken(resolveReferrer(request)))
    }

    private fun redactLettingAgentToken(path: String): String =
        LETTING_AGENT_TOKEN_ROUTE_REGEX.replace(path, REDACTED_LETTING_AGENT_PROPERTY_DETAILS_ROUTE)

    private fun resolveCurrentUrl(request: HttpServletRequest): String {
        val errorUri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI) as? String
        val rawPath = errorUri ?: request.requestURI
        // Spring routes on the decoded path, so a percent-encoded letting agent route must be decoded to be redacted
        return try {
            UriUtils.decode(rawPath, StandardCharsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            rawPath
        }
    }

    private fun resolveReferrer(request: HttpServletRequest): String {
        val refererHeader = request.getHeader("Referer") ?: return EXTERNAL
        return try {
            // The Referer header is supplied by the client and may be malformed
            // (e.g. invalid percent-encoding, bad characters). URI(String) throws
            // URISyntaxException for any value that does not parse per RFC 2396;
            // we treat such values as external rather than propagating a 500.
            val refererUri = URI(refererHeader)
            // Require an explicit host that matches the request server. Hostless,
            // bare-token, or cross-origin referrers are all reported as "external".
            if (refererUri.host == null || !refererUri.host.equals(request.serverName, ignoreCase = true)) {
                EXTERNAL
            } else {
                val path = refererUri.path
                if (path.isNullOrEmpty()) "/" else path
            }
        } catch (_: URISyntaxException) {
            EXTERNAL
        }
    }

    companion object {
        const val CURRENT_URL_ATTR = "plausibleEventCurrentUrl"
        const val REFERRER_ATTR = "plausibleEventReferrer"
        private const val EXTERNAL = "external"
        private const val LETTING_AGENT_TOKEN_PLACEHOLDER = ":token"

        private val LETTING_AGENT_TOKEN_ROUTE_REGEX =
            Regex("^" + LETTING_AGENT_PROPERTY_DETAILS_ROUTE.split("{token}").joinToString("[^/]+") { Regex.escape(it) })
        private val REDACTED_LETTING_AGENT_PROPERTY_DETAILS_ROUTE =
            LETTING_AGENT_PROPERTY_DETAILS_ROUTE.replace("{token}", LETTING_AGENT_TOKEN_PLACEHOLDER)
    }
}
