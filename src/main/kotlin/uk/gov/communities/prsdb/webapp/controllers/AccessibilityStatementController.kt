package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.ABILITY_NET_URL
import uk.gov.communities.prsdb.webapp.constants.ACCESSIBILITY_STATEMENT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.DIGITAL_ACCESSIBILITY_CENTRE_URL
import uk.gov.communities.prsdb.webapp.constants.EQUALITY_ADVISORY_SUPPORT_SERVICE_URL
import uk.gov.communities.prsdb.webapp.constants.WCAG_2_2_URL
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE

@PrsdbController
@RequestMapping(ACCESSIBILITY_STATEMENT_ROUTE)
class AccessibilityStatementController {
    @GetMapping
    fun getAccessibilityStatementPage(model: Model): String {
        model.addAttribute("abilityNetUrl", ABILITY_NET_URL)
        model.addAttribute("equalityAdvisorySupportServiceUrl", EQUALITY_ADVISORY_SUPPORT_SERVICE_URL)
        model.addAttribute("wcagUrl", WCAG_2_2_URL)
        model.addAttribute("digitalAccessibilityCentreUrl", DIGITAL_ACCESSIBILITY_CENTRE_URL)
        return "accessibilityStatement"
    }

    companion object {
        const val ACCESSIBILITY_STATEMENT_ROUTE = "/$ACCESSIBILITY_STATEMENT_PATH_SEGMENT"
    }
}
