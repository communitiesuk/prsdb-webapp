package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.GOV_UK_HOMEPAGE_URL
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT

@PrsdbController
class SignOutController {
    @GetMapping("/$SIGN_OUT_PATH_SEGMENT")
    fun signOut(model: Model): String {
        model.addAttribute("govUkHomepageUrl", GOV_UK_HOMEPAGE_URL)
        model.addAttribute("signInUrl", "/")
        return "signoutPage"
    }
}
