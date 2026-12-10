package uk.gov.communities.prsdb.webapp.controllers.controllerAdvice

import jakarta.servlet.http.HttpServletRequest
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.MessageSource
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbControllerAdvice
import uk.gov.communities.prsdb.webapp.config.filters.CSPNonceFilter.Companion.CSP_NONCE_ATTRIBUTE
import uk.gov.communities.prsdb.webapp.config.interceptors.BackLinkInterceptor.Companion.overrideBackLinkForUrl
import uk.gov.communities.prsdb.webapp.config.security.CrossSiteEntrySecurityConfig.Companion.CROSS_SITE_ENTRY_ROUTES_PREFIX
import uk.gov.communities.prsdb.webapp.config.security.LettingAgentSecurityConfig.Companion.LETTING_AGENT_ROUTES_PREFIX
import uk.gov.communities.prsdb.webapp.constants.BETA_FEEDBACK_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.CROWN_COPYRIGHT_URL
import uk.gov.communities.prsdb.webapp.constants.GOV_LICENCE_URL
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.MHCLG_URL
import uk.gov.communities.prsdb.webapp.constants.PLAUSIBLE_URL
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.AccessibilityStatementController.Companion.ACCESSIBILITY_STATEMENT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CookiesController.Companion.COOKIES_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FeatureFlagOverrideController.Companion.FEATURE_FLAG_OVERRIDES_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.HealthCheckController.Companion.HEALTHCHECK_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.models.viewModels.NavigationLinkViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordBannerService
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.DashboardUrlProvider
import uk.gov.communities.prsdb.webapp.services.FeatureFlagOverrideService
import uk.gov.communities.prsdb.webapp.services.ManageTeamMembersUrlProvider
import java.util.Locale

@PrsdbControllerAdvice
class GlobalModelAttributes(
    private val backUrlStorageService: BackUrlStorageService,
    private val messageSource: MessageSource,
    private val dashboardUrlProvider: DashboardUrlProvider,
    private val manageTeamMembersUrlProvider: ManageTeamMembersUrlProvider,
    private val featureFlagOverrideService: FeatureFlagOverrideService,
    private val actingAsLandlordBannerService: ActingAsLandlordBannerService,
) {
    @Value("\${plausible.site-id}")
    private lateinit var plausibleSiteId: String

    @ModelAttribute
    fun addGlobalModelAttributes(
        model: Model,
        request: HttpServletRequest,
    ) {
        if (request.requestURI == HEALTHCHECK_ROUTE) {
            return
        }

        // Cross-site entry requests mustn't use the session, and only redirect, so need none of this. See CrossSiteEntryController.
        if (request.requestURI.startsWith(CROSS_SITE_ENTRY_ROUTES_PREFIX)) {
            return
        }

        model.addAttribute("cookiesUrl", COOKIES_ROUTE.overrideBackLinkForUrl(backUrlStorageService.storeCurrentUrlReturningKey()))
        model.addAttribute("plausibleUrl", "$PLAUSIBLE_URL/js/pa-$plausibleSiteId.js")
        model.addAttribute("serverGeneratedNonce", getCurrentNonce())

        // Feedback banner attributes
        model.addAttribute("feedbackBannerUrl", BETA_FEEDBACK_SURVEY_URL)

        if (featureFlagOverrideService.hasActiveOverrides()) {
            model.addAttribute("featureFlagOverridesActive", true)
            model.addAttribute("featureFlagOverridesUrl", FEATURE_FLAG_OVERRIDES_ROUTE)
        }

        actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()?.let {
            model.addAttribute("actingAsLandlordBanner", it)
        }

        // Authenticated header attributes
        val principal = request.userPrincipal
        val isOneLoginUser =
            principal is OAuth2AuthenticationToken && principal.authorizedClientRegistrationId == "one-login"
        model.addAttribute("showOneLoginNav", isOneLoginUser)
        val isInternalAccessUser =
            principal is OAuth2AuthenticationToken && principal.authorizedClientRegistrationId == "internal-access"
        model.addAttribute(
            "confirmSignOutUrl",
            if (isInternalAccessUser) LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE else CONFIRM_SIGN_OUT_ROUTE,
        )

        // Footer attributes
        model.addAttribute("privacyUrl", LANDLORD_PRIVACY_NOTICE_URL)
        model.addAttribute(
            "accessibilityStatementUrl",
            ACCESSIBILITY_STATEMENT_ROUTE.overrideBackLinkForUrl(backUrlStorageService.storeCurrentUrlReturningKey()),
        )
        model.addAttribute("mhclgUrl", MHCLG_URL)
        model.addAttribute("licenceUrl", GOV_LICENCE_URL)
        model.addAttribute("copyrightUrl", CROWN_COPYRIGHT_URL)

        // Service name — LC/system operator routes use a different name from the default
        val uri = request.requestURI
        val isCustomServiceName =
            uri.isServicePage(LOCAL_COUNCIL_PATH_SEGMENT) || uri.isServicePage(SYSTEM_OPERATOR_PATH_SEGMENT)
        val serviceNameKey = if (isCustomServiceName) "localCouncilServiceName" else "serviceName"
        val serviceName = messageSource.getMessage(serviceNameKey, null, serviceNameKey, Locale.getDefault())
        model.addAttribute("serviceName", serviceName)
        if (isCustomServiceName || uri.startsWith(LETTING_AGENT_ROUTES_PREFIX)) {
            model.addAttribute("showServiceNavigation", true)
        }

        val navLinks = dashboardUrlProvider.getDashboardNavLinksForCurrentUser(uri).toMutableList()
        manageTeamMembersUrlProvider.getManageTeamMembersUrlForCurrentUser()?.let { manageTeamMembersUrl ->
            navLinks.add(NavigationLinkViewModel(manageTeamMembersUrl, "navLink.manageTeamMembers.title", uri == manageTeamMembersUrl))
        }
        if (navLinks.isNotEmpty()) {
            model.addAttribute("navLinks", navLinks)
        }
    }

    private fun String.isServicePage(pathSegment: String): Boolean = this.startsWith("/$pathSegment/")

    private fun getCurrentNonce(): String {
        val context = RequestContextHolder.getRequestAttributes() as ServletRequestAttributes?
        if (context?.request is HttpServletRequest) {
            val nonce = context.request.getAttribute(CSP_NONCE_ATTRIBUTE)
            if (nonce != null) return nonce.toString()
        }
        return ""
    }
}
