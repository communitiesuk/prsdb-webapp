package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.context.annotation.Bean
import org.springframework.core.annotation.Order
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler
import org.springframework.security.web.header.HeaderWriterFilter
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import uk.gov.communities.prsdb.webapp.config.filters.CSPNonceFilter
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CONTENT_SECURITY_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.PERMISSIONS_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilPrivacyNoticeController
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilStartPageController
import uk.gov.communities.prsdb.webapp.services.UserRolesService

@PrsdbWebConfiguration
@EnableMethodSecurity
class LocalCouncilSecurityConfig(
    val userRolesService: UserRolesService,
    val clientRegistrationRepository: ClientRegistrationRepository,
) {
    @Bean
    @Order(4)
    fun localCouncilSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .securityMatcher("/$LOCAL_COUNCIL_PATH_SEGMENT/**")
            .authorizeHttpRequests { requests ->
                requests
                    .requestMatchers(LocalCouncilPrivacyNoticeController.LOCAL_COUNCIL_PRIVACY_NOTICE_ROUTE)
                    .permitAll()
                    .requestMatchers(LocalCouncilStartPageController.LOCAL_COUNCIL_START_PAGE_ROUTE)
                    .permitAll()
                    .anyRequest()
                    .authenticated()
            }.oauth2Login { oauth ->
                oauth.loginPage("/oauth2/authorization/internal-access")
                oauth.userInfoEndpoint { userInfo ->
                    userInfo.oidcUserService(localCouncilOidcUserService())
                }
                oauth.redirectionEndpoint { redirection ->
                    redirection.baseUri("/$LOCAL_COUNCIL_PATH_SEGMENT/login/oauth2/code/internal-access")
                }
            }.logout { logout ->
                logout.logoutSuccessHandler(localCouncilLogoutSuccessHandler())
            }.csrf { }
            .headers { headers ->
                headers
                    .contentSecurityPolicy { csp ->
                        csp
                            .policyDirectives(CONTENT_SECURITY_POLICY_DIRECTIVES)
                    }
                    .permissionsPolicyHeader {
                            permissions ->
                        permissions
                            .policy(PERMISSIONS_POLICY_DIRECTIVES)
                    }.crossOriginOpenerPolicy { coop ->
                        coop.policy(CrossOriginOpenerPolicy.SAME_ORIGIN)
                    }.crossOriginResourcePolicy { corp ->
                        corp.policy(CrossOriginResourcePolicy.SAME_ORIGIN)
                    }
            }.addFilterBefore(CSPNonceFilter(), HeaderWriterFilter::class.java)

        return http.build()
    }

    fun localCouncilOidcUserService(): OAuth2UserService<OidcUserRequest, OidcUser> =
        UserServiceFactory.create(userRolesService::getLocalCouncilRolesForSubjectId)

    private fun localCouncilLogoutSuccessHandler(): LogoutSuccessHandler {
        val handler = OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository)
        handler.setPostLogoutRedirectUri("{baseUrl}/$SIGN_OUT_PATH_SEGMENT")
        handler.setDefaultTargetUrl("/$SIGN_OUT_PATH_SEGMENT")
        return handler
    }
}
