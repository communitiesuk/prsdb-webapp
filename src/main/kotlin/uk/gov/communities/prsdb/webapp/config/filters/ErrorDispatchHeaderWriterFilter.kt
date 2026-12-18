package uk.gov.communities.prsdb.webapp.config.filters

import jakarta.servlet.DispatcherType
import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.web.header.HeaderWriterFilter
import org.springframework.security.web.header.writers.CacheControlHeadersWriter
import org.springframework.security.web.header.writers.ContentSecurityPolicyHeaderWriter
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter
import org.springframework.security.web.header.writers.HstsHeaderWriter
import org.springframework.security.web.header.writers.PermissionsPolicyHeaderWriter
import org.springframework.security.web.header.writers.XContentTypeOptionsHeaderWriter
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter
import org.springframework.security.web.header.writers.frameoptions.XFrameOptionsHeaderWriter
import uk.gov.communities.prsdb.webapp.config.security.ContentSecurityPolicy
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CROSS_ORIGIN_OPENER_POLICY
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CROSS_ORIGIN_RESOURCE_POLICY
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.PERMISSIONS_POLICY_DIRECTIVES

// Spring Security's HeaderWriterFilter skips error dispatches, so a request rejected before it ran (e.g. by the
// HttpFirewall) would otherwise render the error page without our security headers. These writers must match the
// header config in DefaultSecurityConfig's applySecurityHeaders (plus Spring Security's default headers), so update
// both together. Like Spring's own HeaderWriterFilter, they skip headers already set, so error dispatches after a
// normal request don't get duplicates.
class ErrorDispatchHeaderWriterFilter(
    contentSecurityPolicy: ContentSecurityPolicy,
) : HeaderWriterFilter(
        listOf(
            XContentTypeOptionsHeaderWriter(),
            XXssProtectionHeaderWriter(),
            CacheControlHeadersWriter(),
            HstsHeaderWriter(),
            XFrameOptionsHeaderWriter(XFrameOptionsHeaderWriter.XFrameOptionsMode.DENY),
            ContentSecurityPolicyHeaderWriter(contentSecurityPolicy.directives),
            PermissionsPolicyHeaderWriter(PERMISSIONS_POLICY_DIRECTIVES),
            CrossOriginOpenerPolicyHeaderWriter().apply { setPolicy(CROSS_ORIGIN_OPENER_POLICY) },
            CrossOriginResourcePolicyHeaderWriter().apply { setPolicy(CROSS_ORIGIN_RESOURCE_POLICY) },
        ),
    ) {
    override fun shouldNotFilterErrorDispatch(): Boolean = false

    override fun shouldNotFilter(request: HttpServletRequest): Boolean = request.dispatcherType != DispatcherType.ERROR
}
