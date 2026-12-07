package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.web.client.RestTemplate
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig

class UserServiceFactory {
    companion object {
        /**
         * Creates a user service that grants the roles from [roleIssuer]. If [requiredRegistrationId] is set, roles are only
         * granted to users who signed in through that client registration, so a sign-in through any other provider never
         * picks up those roles.
         */
        fun create(
            roleIssuer: (String) -> List<String>,
            externalHttpClientConfig: ExternalHttpClientConfig,
            requiredRegistrationId: String? = null,
        ): OAuth2UserService<OidcUserRequest, OidcUser> {
            val delegate = createOidcUserService(externalHttpClientConfig)
            return OAuth2UserService { userRequest ->
                val oidcUser = delegate.loadUser(userRequest)
                val subjectId = oidcUser.subject
                val mappedAuthorities = HashSet<GrantedAuthority>()
                val isRequiredRegistrationId =
                    requiredRegistrationId == null || userRequest.clientRegistration.registrationId == requiredRegistrationId
                if (subjectId != null && isRequiredRegistrationId) {
                    val userRoles = roleIssuer(subjectId)
                    mappedAuthorities.addAll(
                        userRoles.map { role ->
                            SimpleGrantedAuthority(role)
                        },
                    )
                }
                DefaultOidcUser(mappedAuthorities, oidcUser.idToken, oidcUser.userInfo)
            }
        }

        private fun createOidcUserService(externalHttpClientConfig: ExternalHttpClientConfig): OidcUserService {
            val userInfoRestOperations =
                RestTemplate(externalHttpClientConfig.createRequestFactory()).apply {
                    errorHandler = OAuth2ErrorResponseErrorHandler()
                }
            return OidcUserService().apply {
                setOauth2UserService(DefaultOAuth2UserService().apply { setRestOperations(userInfoRestOperations) })
            }
        }
    }
}
