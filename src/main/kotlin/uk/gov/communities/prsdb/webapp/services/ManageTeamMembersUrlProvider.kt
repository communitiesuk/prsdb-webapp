package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.ACTING_AS_LANDLORD_TEAM_MEMBERS_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.TEAM_MEMBERS_ROUTE

@PrsdbWebService
class ManageTeamMembersUrlProvider(
    private val featureFlagManager: FeatureFlagManager,
    private val organisationPermissionsProvider: OrganisationPermissionsProvider,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) {
    fun getManageTeamMembersUrlForCurrentUser(): String? {
        // TODO PDJB-1828: Remove this check when the MULTI_USER_ORGANISATIONS flag is removed
        if (!featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)) {
            return null
        }

        if (!organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()) {
            return null
        }

        return if (actingAsLandlordSessionService.isActingAsLandlord()) ACTING_AS_LANDLORD_TEAM_MEMBERS_ROUTE else TEAM_MEMBERS_ROUTE
    }
}
