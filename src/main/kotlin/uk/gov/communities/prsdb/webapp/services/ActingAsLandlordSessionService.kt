package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpSession
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.config.security.ActingAsLandlordAuthenticationToken
import uk.gov.communities.prsdb.webapp.constants.ACTING_AS_USER_ID
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT

@PrsdbWebService
class ActingAsLandlordSessionService(
    private val session: HttpSession,
) {
    fun getActingAsUserId(): String? = session.getAttribute(ACTING_AS_USER_ID) as? String

    fun isActingAsLandlord(): Boolean = getActingAsUserId() != null

    fun setActingAsUserId(userId: String) = session.setAttribute(ACTING_AS_USER_ID, userId)

    fun clearActingAsUserId() = session.removeAttribute(ACTING_AS_USER_ID)

    // Redirect straight to the acting route rather than relying on ActingAsLandlordRedirectFilter, as flash attributes
    // are only delivered to the exact path redirected to
    fun getLandlordPathForCurrentUser(landlordPath: String): String = getLandlordPathForSession(session, landlordPath)

    fun getActingSystemOperatorId(): String? =
        (SecurityContextHolder.getContext().authentication as? ActingAsLandlordAuthenticationToken)?.systemOperatorId

    companion object {
        // For callers that aren't Spring beans, e.g. journey destinations
        fun getLandlordPathForSession(
            session: HttpSession?,
            landlordPath: String,
        ): String = if (session?.getAttribute(ACTING_AS_USER_ID) != null) "/$SYSTEM_OPERATOR_PATH_SEGMENT$landlordPath" else landlordPath
    }
}
