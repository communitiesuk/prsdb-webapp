package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.DASHBOARD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.ROLE_SYSTEM_OPERATOR_ADMIN
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.GeneratePassphraseController.Companion.GENERATE_PASSPHRASE_URL
import uk.gov.communities.prsdb.webapp.controllers.ManageLocalCouncilAdminsController.Companion.INVITE_LOCAL_COUNCIL_ADMIN_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.MetricsController.Companion.METRICS_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController.Companion.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController.Companion.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemHealthController.Companion.SYSTEM_HEALTH_URL

@PreAuthorize("hasRole('SYSTEM_OPERATOR')")
@PrsdbController
@RequestMapping("/$SYSTEM_OPERATOR_PATH_SEGMENT")
class SystemOperatorDashboardController(
    private val featureFlagManager: FeatureFlagManager,
) {
    @GetMapping
    fun index(): CharSequence = "redirect:$SYSTEM_OPERATOR_DASHBOARD_URL"

    @GetMapping("/$DASHBOARD_PATH_SEGMENT")
    fun systemOperatorDashboard(
        model: Model,
        request: HttpServletRequest,
    ): String {
        model.addAttribute("generatePassphraseUrl", GENERATE_PASSPHRASE_URL)
        model.addAttribute("inviteLocalCouncilAdminUrl", INVITE_LOCAL_COUNCIL_ADMIN_ROUTE)
        model.addAttribute("metricsUrl", METRICS_URL)
        // TODO PDJB-2288: Always add the search and register landlord urls when the ACT_AS_LANDLORD flag is removed
        if (featureFlagManager.checkFeature(ACT_AS_LANDLORD)) {
            model.addAttribute("searchPropertyUrl", SYSTEM_OPERATOR_SEARCH_PROPERTY_URL)
            model.addAttribute("searchLandlordUrl", SYSTEM_OPERATOR_SEARCH_LANDLORD_URL)
            model.addAttribute("registerLandlordUrl", ASSISTED_LANDLORD_REGISTRATION_ROUTE)
        }
        if (request.isUserInRole(ROLE_SYSTEM_OPERATOR_ADMIN)) {
            model.addAttribute("systemHealthUrl", SYSTEM_HEALTH_URL)
            // TODO PDJB-1709: Remove the null check so the button always shows for admins
            MANAGE_SYSTEM_OPERATORS_URL?.let { model.addAttribute("manageSystemOperatorsUrl", it) }
        }
        return "systemOperatorDashboard"
    }

    companion object {
        const val SYSTEM_OPERATOR_DASHBOARD_URL = "/$SYSTEM_OPERATOR_PATH_SEGMENT/$DASHBOARD_PATH_SEGMENT"

        // TODO PDJB-1709: Replace with the manage system operators route
        private val MANAGE_SYSTEM_OPERATORS_URL: String? = null
    }
}
