package uk.gov.communities.prsdb.webapp.services

import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_ROLES
import uk.gov.communities.prsdb.webapp.constants.ROLE_ACTING_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ROLE_LOCAL_COUNCIL_ADMIN
import uk.gov.communities.prsdb.webapp.constants.ROLE_LOCAL_COUNCIL_USER
import uk.gov.communities.prsdb.webapp.constants.ROLE_SYSTEM_OPERATOR
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.ACTING_AS_LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.models.viewModels.NavigationLinkViewModel

@PrsdbWebService
class DashboardUrlProvider(
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) {
    fun getDashboardNavLinksForCurrentUser(currentUri: String): List<NavigationLinkViewModel> {
        val authorities =
            SecurityContextHolder.getContext().authentication
                ?.authorities
                ?.mapNotNull { it.authority }
                ?: return emptyList()

        if (isActingAsLandlord(authorities)) {
            return listOf(
                navLink(ACTING_AS_LANDLORD_DASHBOARD_URL, "navLink.landlordDashboard.title", currentUri),
                navLink(SYSTEM_OPERATOR_DASHBOARD_URL, "navLink.systemOperatorDashboard.title", currentUri),
            )
        }

        return listOfNotNull(getDashboardUrl(authorities)?.let { navLink(it, "navLink.dashboard.title", currentUri) })
    }

    private fun isActingAsLandlord(authorities: List<String>): Boolean =
        authorities.contains(ROLE_ACTING_AS_LANDLORD) || actingAsLandlordSessionService.isActingAsLandlord()

    private fun getDashboardUrl(authorities: List<String>): String? =
        when {
            authorities.any { it in LANDLORD_ROLES } -> LANDLORD_DASHBOARD_URL
            authorities.contains(ROLE_LOCAL_COUNCIL_USER) || authorities.contains(ROLE_LOCAL_COUNCIL_ADMIN) ->
                LOCAL_COUNCIL_DASHBOARD_URL
            authorities.contains(ROLE_SYSTEM_OPERATOR) -> SYSTEM_OPERATOR_DASHBOARD_URL
            else -> null
        }

    private fun navLink(
        href: String,
        messageProperty: String,
        currentUri: String,
    ) = NavigationLinkViewModel(href, messageProperty, currentUri == href)
}
