package uk.gov.communities.prsdb.webapp.testHelpers

import org.springframework.mock.web.MockHttpSession
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.oidc.OidcIdToken
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser
import org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
import uk.gov.communities.prsdb.webapp.constants.ACTING_AS_USER_ID
import uk.gov.communities.prsdb.webapp.constants.ROLE_SYSTEM_OPERATOR
import java.time.Instant

class ActingAsLandlordTestHelper {
    companion object {
        fun createSession(
            context: SecurityContext,
            actingAsUserId: String?,
        ) = MockHttpSession().apply {
            setAttribute(SPRING_SECURITY_CONTEXT_KEY, context)
            actingAsUserId?.let { setAttribute(ACTING_AS_USER_ID, it) }
        }

        fun createActingSession(
            systemOperatorUserId: String,
            landlordUserId: String,
        ) = createSession(SecurityContextImpl(createOneLoginToken(systemOperatorUserId, ROLE_SYSTEM_OPERATOR)), landlordUserId)

        fun createOneLoginToken(
            subject: String,
            role: String,
        ): OAuth2AuthenticationToken {
            val authorities = listOf(SimpleGrantedAuthority(role))
            val idToken =
                OidcIdToken
                    .withTokenValue("id-token")
                    .subject(subject)
                    .issuer("http://localhost")
                    .issuedAt(Instant.now())
                    .expiresAt(Instant.now().plusSeconds(300))
                    .build()
            return OAuth2AuthenticationToken(DefaultOidcUser(authorities, idToken), authorities, "one-login")
        }
    }
}
