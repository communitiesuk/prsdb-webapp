package uk.gov.communities.prsdb.webapp.services

import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.ROLE_ORG_ADMIN

@PrsdbWebService
class OrganisationPermissionsProvider {
    fun canCurrentUserPerformOrgAdminActions(): Boolean =
        SecurityContextHolder
            .getContext()
            .authentication
            ?.authorities
            ?.any { it.authority == ROLE_ORG_ADMIN }
            ?: false
}
