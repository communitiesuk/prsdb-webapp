package uk.gov.communities.prsdb.webapp.services

import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.ROLE_ACTING_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.ACTING_AS_LANDLORD_TEAM_MEMBERS_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.TEAM_MEMBERS_ROUTE

@PrsdbWebService
class ManageTeamMembersUrlProvider(
    private val featureFlagManager: FeatureFlagManager,
    private val organisationPermissionsProvider: OrganisationPermissionsProvider,
) {
    fun getManageTeamMembersUrlForCurrentUser(): String? {
        // TODO PDJB-1828: Remove this check when the MULTI_USER_ORGANISATIONS flag is removed
        if (!featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)) {
            return null
        }

        if (!organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()) {
            return null
        }

        return if (isActingAsLandlord()) ACTING_AS_LANDLORD_TEAM_MEMBERS_ROUTE else TEAM_MEMBERS_ROUTE
    }

    private fun isActingAsLandlord(): Boolean =
        SecurityContextHolder
            .getContext()
            .authentication
            ?.authorities
            ?.any { it.authority == ROLE_ACTING_AS_LANDLORD }
            ?: false
}
