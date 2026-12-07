package uk.gov.communities.prsdb.webapp.database.audit

import org.hibernate.envers.RevisionListener
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.context.request.RequestAttributes
import org.springframework.web.context.request.RequestContextHolder
import uk.gov.communities.prsdb.webapp.config.interceptors.LettingAgentAccessInterceptor
import uk.gov.communities.prsdb.webapp.config.security.ActingAsLandlordAuthenticationToken
import uk.gov.communities.prsdb.webapp.database.entity.AuditRevision

class AuditRevisionListener : RevisionListener {
    override fun newRevision(revisionEntity: Any) {
        val revision = revisionEntity as AuditRevision
        revision.userSubjectIdentifier = currentUserSubjectIdentifier()
        revision.lettingAgentAccessId = currentLettingAgentAccessId()
        revision.taskName = currentTaskName
    }

    private fun currentUserSubjectIdentifier(): String? {
        val authentication =
            SecurityContextHolder
                .getContext()
                .authentication
                ?.takeIf { it.isAuthenticated && it !is AnonymousAuthenticationToken }
        // While acting, the authentication's name is the landlord's, but the change was made by the system operator
        return (authentication as? ActingAsLandlordAuthenticationToken)?.systemOperatorId ?: authentication?.name
    }

    private fun currentLettingAgentAccessId(): Long? =
        RequestContextHolder
            .getRequestAttributes()
            ?.getAttribute(LettingAgentAccessInterceptor.LETTING_AGENT_ACCESS_ID_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST)
            as? Long

    companion object {
        // Envers creates this listener itself rather than through Spring, so AuditTaskNameRecorder sets this at startup
        @Volatile
        var currentTaskName: String? = null
    }
}
