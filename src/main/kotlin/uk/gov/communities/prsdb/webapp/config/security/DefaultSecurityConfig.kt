package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.firewall.HttpFirewall
import org.springframework.security.web.firewall.StrictHttpFirewall
import org.springframework.security.web.header.HeaderWriterFilter
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import uk.gov.communities.prsdb.webapp.config.filters.CSPNonceFilter
import uk.gov.communities.prsdb.webapp.config.filters.ErrorDispatchHeaderWriterFilter
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CONTENT_SECURITY_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CROSS_ORIGIN_OPENER_POLICY
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.CROSS_ORIGIN_RESOURCE_POLICY
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.PERMISSIONS_POLICY_DIRECTIVES
import uk.gov.communities.prsdb.webapp.constants.ASSETS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.ERROR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.MAINTENANCE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.PLAUSIBLE_URL
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.AwsSecurityAgentDomainVerificationController.Companion.AWS_SECURITY_AGENT_DOMAIN_VERIFICATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CookiesController.Companion.COOKIES_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FeatureFlagOverrideController.Companion.FEATURE_FLAG_OVERRIDES_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.HealthCheckController.Companion.HEALTHCHECK_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.PerformanceTestFormSubmissionController
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController
import uk.gov.communities.prsdb.webapp.controllers.SignOutController
import uk.gov.communities.prsdb.webapp.services.UserRolesService

@PrsdbWebConfiguration
@EnableMethodSecurity
class DefaultSecurityConfig(
    val clientRegistrationRepository: ClientRegistrationRepository,
    @Value("\${features.overrides-enabled:false}") private val featureFlagOverridesEnabled: Boolean,
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    fun defaultSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .authorizeHttpRequests { requests ->
                if (featureFlagOverridesEnabled) {
                    requests.requestMatchers(FEATURE_FLAG_OVERRIDES_ROUTE).permitAll()
                }
                requests
                    .requestMatchers("/")
                    .permitAll()
                    .requestMatchers(HEALTHCHECK_ROUTE)
                    .permitAll()
                    .requestMatchers(AWS_SECURITY_AGENT_DOMAIN_VERIFICATION_ROUTE)
                    .permitAll()
                    .requestMatchers(RegisterLandlordController.LANDLORD_REGISTRATION_ROUTE)
                    .permitAll()
                    .requestMatchers(PerformanceTestFormSubmissionController.PERFORMANCE_TEST_FORM_SUBMISSION_ROUTE)
                    .permitAll()
                    .requestMatchers("/$SIGN_OUT_PATH_SEGMENT")
                    .permitAll()
                    .requestMatchers("/$ASSETS_PATH_SEGMENT/**")
                    .permitAll()
                    .requestMatchers("/$ERROR_PATH_SEGMENT/**")
                    .permitAll()
                    .requestMatchers("/check/**")
                    .permitAll()
                    .requestMatchers("/local/**")
                    .permitAll()
                    .requestMatchers("$COOKIES_ROUTE/**")
                    .permitAll()
                    .requestMatchers(ACCESSIBILITY_STATEMENT_ROUTE)
                    .permitAll()
                    .requestMatchers("/$MAINTENANCE_PATH_SEGMENT")
                    .permitAll()
                    .anyRequest()
                    .authenticated()
            }.oauth2Login { oauth ->
                oauth.loginPage("/oauth2/authorization/one-login")
            }.logout { logout ->
                logout.logoutSuccessHandler(oidcLogoutSuccessHandler())
            }.csrf { requests ->
                requests.ignoringRequestMatchers("/local/**")
            }.applySecurityHeaders()
            .addFilterAfter(ErrorDispatchHeaderWriterFilter(), HeaderWriterFilter::class.java)

        return http.build()
    }

    @Bean
    fun allRolesOidcUserService(userRolesService: UserRolesService): OAuth2UserService<OidcUserRequest, OidcUser> =
        UserServiceFactory.create(userRolesService::getAllRolesForSubjectId, externalHttpClientConfig)

    @Bean
    fun securityContextRepository(): SecurityContextRepository =
        ActingTokenRejectingSecurityContextRepository(HttpSessionSecurityContextRepository())

    @Bean
    fun httpFirewall(): HttpFirewall =
        StrictHttpFirewall().apply {
            // Block NUL which is not accepted by Postgres
            setAllowedParameterValues { value -> !value.contains(NUL_CHARACTER) }
        }

    private fun oidcLogoutSuccessHandler(): LogoutSuccessHandler {
        val oneLoginHandler = oidcLogoutSuccessHandler("/$SIGN_OUT_PATH_SEGMENT")
        val localCouncilHandler = oidcLogoutSuccessHandler(SignOutController.LOCAL_COUNCIL_SIGN_OUT_ROUTE)
        return LogoutSuccessHandler { request, response, authentication ->
            // Every sign out POSTs to /logout, which only this filter chain matches, so the local council
            // signed-out page has to be chosen here from the identity provider the user signed in with
            val isInternalAccessUser =
                authentication is OAuth2AuthenticationToken && authentication.authorizedClientRegistrationId == "internal-access"
            val handler = if (isInternalAccessUser) localCouncilHandler else oneLoginHandler
            handler.onLogoutSuccess(request, response, authentication)
        }
    }

    private fun oidcLogoutSuccessHandler(signedOutPath: String): LogoutSuccessHandler {
        val oidcLogoutSuccessHandler = OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository)
        oidcLogoutSuccessHandler.setPostLogoutRedirectUri("{baseUrl}$signedOutPath")
        oidcLogoutSuccessHandler.setDefaultTargetUrl(signedOutPath)
        return oidcLogoutSuccessHandler
    }

    companion object {
        const val NUL_CHARACTER = '\u0000'

        const val CONTENT_SECURITY_POLICY_DIRECTIVES =
            "default-src 'self'; " +
                "script-src 'self' 'nonce-' $PLAUSIBLE_URL; " +
                "connect-src 'self' $PLAUSIBLE_URL; " +
                "img-src 'self'; " +
                "style-src 'self'; " +
                "object-src 'none'; base-uri 'none'; frame-ancestors 'none'; " +
                "form-action 'self' " +
                // Form submissions can redirect to these external services:
                // - GOV.UK One Login (signing in and out)
                "https://*.account.gov.uk " +
                // - Internal access (signing in and out)
                "https://*.service.security.gov.uk " +
                // - GOV.UK Pay (starting a payment)
                "https://*.payments.service.gov.uk " +
                // - Encoded PayNow (starting a payment)
                "https://*.encoded.services;"

        // The permission policy directives are from:
        // https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Permissions-Policy#directives
        // This is the list of permissions that we are blocking.
        const val PERMISSIONS_POLICY_DIRECTIVES =
            "accelerometer=(), aria-notify=(), attribution-reporting=(), " +
                "autoplay=(), bluetooth=(), browsing-topics=(), camera=(), captured-surface-control=(), " +
                "compute-pressure=(), cross-origin-isolated=(), deferred-fetch=(), deferred-fetch-minimal=(), " +
                "display-capture=(), encrypted-media=(), fullscreen=(), gamepad=(), geolocation=(), " +
                "gyroscope=(), hid=(), identity-credentials-get=(), idle-detection=(), language-detector=(), local-fonts=(), " +
                "magnetometer=(), microphone=(), midi=(), on-device-speech-recognition=(), otp-credentials=(), payment=(), " +
                "picture-in-picture=(), publickey-credentials-create=(), publickey-credentials-get=(), screen-wake-lock=(), " +
                "serial=(), storage-access=(), summarizer=(), translator=(), usb=(), web-share=(), " +
                "window-management=(), xr-spatial-tracking=()"

        val CROSS_ORIGIN_OPENER_POLICY = CrossOriginOpenerPolicy.SAME_ORIGIN

        val CROSS_ORIGIN_RESOURCE_POLICY = CrossOriginResourcePolicy.SAME_ORIGIN
    }
}

// ErrorDispatchHeaderWriterFilter writes these headers on error dispatches, so update it when changing them.
fun HttpSecurity.applySecurityHeaders(): HttpSecurity =
    this
        .headers { headers ->
            headers
                .contentSecurityPolicy { csp ->
                    csp.policyDirectives(CONTENT_SECURITY_POLICY_DIRECTIVES)
                }.permissionsPolicyHeader { permissions ->
                    permissions.policy(PERMISSIONS_POLICY_DIRECTIVES)
                }.crossOriginOpenerPolicy { coop ->
                    coop.policy(CROSS_ORIGIN_OPENER_POLICY)
                }.crossOriginResourcePolicy { corp ->
                    corp.policy(CROSS_ORIGIN_RESOURCE_POLICY)
                }
        }.addFilterBefore(CSPNonceFilter(), HeaderWriterFilter::class.java)
