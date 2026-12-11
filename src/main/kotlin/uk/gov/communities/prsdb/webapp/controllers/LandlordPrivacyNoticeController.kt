package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.constants.PRIVACY_NOTICE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.LandlordPrivacyNoticeController.Companion.LANDLORD_PRIVACY_NOTICE_ROUTE

@PrsdbController
@RequestMapping(
    LANDLORD_PRIVACY_NOTICE_ROUTE,
    "/$PRIVACY_NOTICE_PATH_SEGMENT",
    "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_PRIVACY_NOTICE_ROUTE",
)
class LandlordPrivacyNoticeController {
    @GetMapping
    fun redirectToPrivacyNotice(): String = "redirect:$LANDLORD_PRIVACY_NOTICE_URL"

    companion object {
        const val LANDLORD_PRIVACY_NOTICE_ROUTE = "/$LANDLORD_PATH_SEGMENT/$PRIVACY_NOTICE_PATH_SEGMENT"
    }
}
