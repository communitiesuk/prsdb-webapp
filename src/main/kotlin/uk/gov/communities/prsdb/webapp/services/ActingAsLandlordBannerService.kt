package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.controllers.ActingAsLandlordController.Companion.STOP_ACTING_ROUTE
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.exceptions.MultipleLandlordsForUserException
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.ActingAsLandlordBannerViewModel

@PrsdbWebService
class ActingAsLandlordBannerService(
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
    private val userToLandlordService: UserToLandlordService,
    private val organisationalLandlordUserService: OrganisationalLandlordUserService,
) {
    fun getActingAsLandlordBannerViewModel(): ActingAsLandlordBannerViewModel? {
        // Normally we'd get the ID from the ActingAsLandlordAuthenticationToken, but this is only available on system operator acting as
        // landlord URLs. The banner needs to work on regular system operator pages too.
        val actingAsUserId = actingAsLandlordSessionService.getActingAsUserId() ?: return null
        // Still show the stop acting button if the landlord can't be determined, so the system operator has a way out of any error pages
        val landlord =
            try {
                userToLandlordService.getLandlordForBaseUserIdOrNull(actingAsUserId)
            } catch (_: MultipleLandlordsForUserException) {
                null
            } ?: return ActingAsLandlordBannerViewModel(null, null, null, STOP_ACTING_ROUTE)
        val registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString()

        if (landlord is OrganisationalLandlord) {
            val member =
                organisationalLandlordUserService.getOrganisationalLandlordUserInOrganisationByBaseUserId(landlord.id, actingAsUserId)
            return ActingAsLandlordBannerViewModel(member.name, landlord.name, registrationNumber, STOP_ACTING_ROUTE)
        }

        return ActingAsLandlordBannerViewModel(landlord.name, null, registrationNumber, STOP_ACTING_ROUTE)
    }
}
