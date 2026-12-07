package uk.gov.communities.prsdb.webapp.config.security

import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.core.context.DeferredSecurityContext
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.web.context.HttpRequestResponseHolder
import org.springframework.security.web.context.SecurityContextRepository

/**
 * Ignores a stored sign-in from any client registration other than [registrationId], so a session signed in through one
 * provider is treated as signed out on a chain that needs the other provider.
 */
class RegistrationIdFilteringSecurityContextRepository(
    private val delegate: SecurityContextRepository,
    private val registrationId: String,
) : SecurityContextRepository by delegate {
    override fun loadDeferredContext(request: HttpServletRequest): DeferredSecurityContext {
        val deferred = delegate.loadDeferredContext(request)
        return object : DeferredSecurityContext {
            override fun get(): SecurityContext = filter(deferred.get())

            override fun isGenerated(): Boolean = deferred.isGenerated || !isFromRegistration(deferred.get())
        }
    }

    @Deprecated("Deprecated in SecurityContextRepository")
    override fun loadContext(requestResponseHolder: HttpRequestResponseHolder): SecurityContext =
        @Suppress("DEPRECATION")
        filter(delegate.loadContext(requestResponseHolder))

    private fun filter(context: SecurityContext): SecurityContext =
        if (isFromRegistration(context)) context else SecurityContextHolder.createEmptyContext()

    private fun isFromRegistration(context: SecurityContext): Boolean {
        val authentication = context.authentication
        return authentication is OAuth2AuthenticationToken && authentication.authorizedClientRegistrationId == registrationId
    }
}
