package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.Landlord

@PrsdbWebService
class LandlordActiveStatusService(
    private val userToLandlordService: UserToLandlordService,
) {
    fun isCurrentLandlordInactive(): Boolean =
        userToLandlordService.getCurrentLandlordForUserOrNull()?.let { isLandlordInactive(it) } ?: false

    fun isLandlordInactive(landlord: Landlord): Boolean = !landlord.isActive
}
