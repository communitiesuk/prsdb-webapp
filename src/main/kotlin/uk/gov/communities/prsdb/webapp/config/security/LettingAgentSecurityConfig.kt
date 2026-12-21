package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.context.annotation.Bean
import org.springframework.core.annotation.Order
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.csrf.CsrfFilter
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import uk.gov.communities.prsdb.webapp.config.filters.MultipartFormDataFilter
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LETTING_AGENT_PATH_SEGMENT

@PrsdbWebConfiguration
@EnableMethodSecurity
class LettingAgentSecurityConfig(
    private val contentSecurityPolicy: ContentSecurityPolicy,
) {
    @Bean
    @Order(2)
    fun lettingAgentSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        // TODO PDJB-2537: Remove the MultipartFormDataFilter when the PRESIGNED_POST_UPLOADS flag is removed
        http
            .securityMatcher(LETTING_AGENT_ROUTES_PATTERN)
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.ALWAYS) }
            .authorizeHttpRequests { requests ->
                requests
                    // Letting agent routes are only available to anonymous users (as login is not implemented for letting agents)
                    // Restricting which letting agent routes are available is handled by the LettingAgentAccessInterceptor and its config.
                    .anyRequest()
                    .anonymous()
            }.addFilterBefore(MultipartFormDataFilter(HttpSessionCsrfTokenRepository()), CsrfFilter::class.java)
            .applySecurityHeaders(contentSecurityPolicy)

        return http.build()
    }

    companion object {
        const val LETTING_AGENT_ROUTES_PREFIX = "/$LANDLORD_PATH_SEGMENT/$LETTING_AGENT_PATH_SEGMENT/"

        const val LETTING_AGENT_ROUTES_PATTERN = "$LETTING_AGENT_ROUTES_PREFIX**"
    }
}
