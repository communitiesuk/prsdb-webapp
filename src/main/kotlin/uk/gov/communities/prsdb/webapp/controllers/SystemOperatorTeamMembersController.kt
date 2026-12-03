package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriTemplate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AvailableWhenFeatureEnabled
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.ORGANISATIONAL_LANDLORD_INVITATION_LIFETIME_IN_DAYS
import uk.gov.communities.prsdb.webapp.controllers.LandlordDetailsController.Companion.LANDLORD_DETAILS_FOR_SYSTEM_OPERATOR_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorTeamMembersController.Companion.SYSTEM_OPERATOR_TEAM_MEMBERS_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.ADMINISTRATORS_FRAGMENT
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.EDITORS_FRAGMENT
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.INVITATIONS_FRAGMENT
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController.Companion.TEAM_MEMBERS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.TeamMembersViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordUserService

@PreAuthorize("hasRole('SYSTEM_OPERATOR')")
@PrsdbController
@RequestMapping(SYSTEM_OPERATOR_TEAM_MEMBERS_ROUTE)
class SystemOperatorTeamMembersController(
    private val landlordService: LandlordService,
    private val organisationalLandlordUserService: OrganisationalLandlordUserService,
    private val organisationalLandlordInvitationService: OrganisationalLandlordInvitationService,
    private val actingAsLandlordService: ActingAsLandlordService,
    private val featureFlagManager: FeatureFlagManager,
) {
    @GetMapping
    // TODO PDJB-1828: Remove this annotation when the MULTI_USER_ORGANISATIONS flag is removed
    @AvailableWhenFeatureEnabled(MULTI_USER_ORGANISATIONS)
    fun getTeamMembers(
        @PathVariable id: Long,
        model: Model,
    ): String {
        // TODO PDJB-2288: Remove this check when the ACT_AS_LANDLORD flag is removed
        if (!featureFlagManager.checkFeature(ACT_AS_LANDLORD)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Acting as a landlord is not enabled")
        }

        val organisation =
            landlordService.retrieveLandlordById(id) as? OrganisationalLandlord
                ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organisation landlord $id not found")

        val teamMembers =
            TeamMembersViewModel.forSystemOperator(
                organisationalLandlordUserService.getOrganisationalLandlordUsers(organisation),
                organisationalLandlordInvitationService.getInvitationsForOrganisation(organisation),
                id,
                actingAsLandlordService::canActAsOrganisationMember,
            )
        model.addAttribute("teamMembers", teamMembers)
        model.addAttribute("administratorsTabId", ADMINISTRATORS_FRAGMENT)
        model.addAttribute("editorsTabId", EDITORS_FRAGMENT)
        model.addAttribute("invitationsTabId", INVITATIONS_FRAGMENT)
        model.addAttribute("invitationLifetimeInDays", ORGANISATIONAL_LANDLORD_INVITATION_LIFETIME_IN_DAYS)
        model.addAttribute("organisationName", organisation.name)
        model.addAttribute("backUrl", LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(id))

        return "teamMembers"
    }

    companion object {
        const val SYSTEM_OPERATOR_TEAM_MEMBERS_ROUTE = "$LANDLORD_DETAILS_FOR_SYSTEM_OPERATOR_ROUTE/$TEAM_MEMBERS_PATH_SEGMENT"

        fun getSystemOperatorTeamMembersPath(landlordId: Long): String =
            UriTemplate(SYSTEM_OPERATOR_TEAM_MEMBERS_ROUTE).expand(mapOf("id" to landlordId)).toASCIIString()
    }
}
