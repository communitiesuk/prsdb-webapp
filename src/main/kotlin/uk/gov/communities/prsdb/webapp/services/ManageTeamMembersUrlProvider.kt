package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.ACTING_AS_LANDLORD_TEAM_MEMBERS_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.TEAM_MEMBERS_ROUTE

@PrsdbWebService
class ManageTeamMembersUrlProvider(
    private val organisationPermissionsProvider: OrganisationPermissionsProvider,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) {
    fun getManageTeamMembersUrlForCurrentUser(): String? {
        if (!organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()) {
            return null
        }

        return if (actingAsLandlordSessionService.isActingAsLandlord()) ACTING_AS_LANDLORD_TEAM_MEMBERS_ROUTE else TEAM_MEMBERS_ROUTE
    }
}
