package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpSession
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.ASSISTED_LANDLORD_ID

@PrsdbWebService
class AssistedLandlordRegistrationConfirmationService(
    private val session: HttpSession,
) {
    fun setLastLandlordRegisteredThisSession(id: Long) = session.setAttribute(ASSISTED_LANDLORD_ID, id)

    fun getLastLandlordRegisteredThisSession() = session.getAttribute(ASSISTED_LANDLORD_ID)?.toString()?.toLong()
}
