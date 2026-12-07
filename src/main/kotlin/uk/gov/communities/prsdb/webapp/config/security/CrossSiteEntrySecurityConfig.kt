package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.context.annotation.Bean
import org.springframework.core.annotation.Order
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.header.HeaderWriterFilter
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import uk.gov.communities.prsdb.webapp.config.filters.CSPNonceFilter
import uk.gov.communities.prsdb.webapp.config.filters.RedirectOnlyFilter
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CONTENT_SECURITY_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.PERMISSIONS_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController.Companion.CROSS_SITE_ENTRY_ROUTE

@PrsdbWebConfiguration
@EnableMethodSecurity
class CrossSiteEntrySecurityConfig {
    // POSTs from other sites have no session cookie or CSRF token, and the endpoints only redirect, so need neither.
    // See CrossSiteEntryController.
    @Bean
    @Order(0)
    fun crossSiteEntrySecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .securityMatcher(CROSS_SITE_ENTRY_ROUTES_PATTERN)
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { requests ->
                requests
                    .requestMatchers(HttpMethod.POST)
                    .permitAll()
                    .anyRequest()
                    .denyAll()
            }.csrf { it.disable() }
            .headers { headers ->
                headers
                    .contentSecurityPolicy { csp ->
                        csp
                            .policyDirectives(CONTENT_SECURITY_POLICY_DIRECTIVES)
                    }.permissionsPolicyHeader { permissions ->
                        permissions
                            .policy(PERMISSIONS_POLICY_DIRECTIVES)
                    }
            }.addFilterBefore(CSPNonceFilter(), HeaderWriterFilter::class.java)
            // After HeaderWriterFilter, so replaced responses keep the security headers
            .addFilterAfter(RedirectOnlyFilter(), HeaderWriterFilter::class.java)

        return http.build()
    }

    companion object {
        const val CROSS_SITE_ENTRY_ROUTES_PREFIX = "$CROSS_SITE_ENTRY_ROUTE/"

        const val CROSS_SITE_ENTRY_ROUTES_PATTERN = "$CROSS_SITE_ENTRY_ROUTES_PREFIX**"
    }
}
