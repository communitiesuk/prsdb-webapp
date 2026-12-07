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
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import uk.gov.communities.prsdb.webapp.constants.INTERNAL_ACCESS_REGISTRATION_ID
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
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Bean
    @Order(4)
    fun localCouncilSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .securityMatcher("/$LOCAL_COUNCIL_PATH_SEGMENT/**")
            .acceptOnlyInternalAccessSignIns()
            .authorizeHttpRequests { requests ->
                requests
                    .requestMatchers(LocalCouncilPrivacyNoticeController.LOCAL_COUNCIL_PRIVACY_NOTICE_ROUTE)
                    .permitAll()
                    .requestMatchers(LocalCouncilStartPageController.LOCAL_COUNCIL_START_PAGE_ROUTE)
                    .permitAll()
                    .anyRequest()
                    .authenticated()
            }.oauth2Login { oauth ->
                oauth.loginPage("/oauth2/authorization/$INTERNAL_ACCESS_REGISTRATION_ID")
                oauth.userInfoEndpoint { userInfo ->
                    userInfo.oidcUserService(localCouncilOidcUserService())
                }
                oauth.redirectionEndpoint { redirection ->
                    redirection.baseUri("/$LOCAL_COUNCIL_PATH_SEGMENT/login/oauth2/code/$INTERNAL_ACCESS_REGISTRATION_ID")
                }
            }.logout { logout ->
                logout.logoutSuccessHandler(localCouncilLogoutSuccessHandler())
            }.csrf { }
            .applySecurityHeaders()

        return http.build()
    }

    // Treats sessions signed in through One Login as signed out, so council users must use Internal Access
    private fun HttpSecurity.acceptOnlyInternalAccessSignIns(): HttpSecurity =
        securityContext {
            it.securityContextRepository(
                RegistrationIdFilteringSecurityContextRepository(HttpSessionSecurityContextRepository(), INTERNAL_ACCESS_REGISTRATION_ID),
            )
        }

    fun localCouncilOidcUserService(): OAuth2UserService<OidcUserRequest, OidcUser> =
        UserServiceFactory.create(
            userRolesService::getLocalCouncilRolesForSubjectId,
            externalHttpClientConfig,
            requiredRegistrationId = INTERNAL_ACCESS_REGISTRATION_ID,
        )

    private fun localCouncilLogoutSuccessHandler(): LogoutSuccessHandler {
        val handler = OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository)
        handler.setPostLogoutRedirectUri("{baseUrl}/$SIGN_OUT_PATH_SEGMENT")
        handler.setDefaultTargetUrl("/$SIGN_OUT_PATH_SEGMENT")
        return handler
    }
}
