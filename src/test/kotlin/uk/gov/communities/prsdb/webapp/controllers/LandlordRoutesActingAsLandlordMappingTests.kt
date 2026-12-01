package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.core.annotation.AnnotatedElementUtils
import org.springframework.core.type.filter.AnnotationTypeFilter
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LETTING_AGENT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.AcceptOrganisationalLandlordUserInvitationController.Companion.ACCEPT_INVITATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FailoverTestController.Companion.ERROR_501_URL_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FailoverTestController.Companion.ERROR_502_URL_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FailoverTestController.Companion.ERROR_503_URL_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FailoverTestController.Companion.ERROR_504_URL_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_BASE_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_ROUTE

class LandlordRoutesActingAsLandlordMappingTests {
    @Test
    fun `every landlord route is also mapped under the system operator acting area`() {
        val unmappedRoutes = findLandlordRoutesWithoutActingMapping().filterNot { it.controller in NOT_YET_MAPPED }

        assertTrue(
            unmappedRoutes.isEmpty(),
            "Map these under /$SYSTEM_OPERATOR_PATH_SEGMENT, or add them to PERMANENT_EXCLUSIONS with a reason:\n" +
                unmappedRoutes.joinToString("\n"),
        )
    }

    // TODO PDJB-1915: Delete this test and NOT_YET_MAPPED once every landlord controller is mapped
    @Test
    fun `controllers on the not yet mapped list still have a landlord route without an acting mapping`() {
        val controllersWithUnmappedRoutes = findLandlordRoutesWithoutActingMapping().map { it.controller }.toSet()

        val staleEntries = NOT_YET_MAPPED - controllersWithUnmappedRoutes

        assertTrue(
            staleEntries.isEmpty(),
            "Remove these from NOT_YET_MAPPED: ${staleEntries.joinToString { it.simpleName }}",
        )
    }

    private data class UnmappedRoute(
        val controller: Class<*>,
        val methodName: String,
        val missingPath: String,
    ) {
        override fun toString() = "${controller.simpleName}.$methodName is not mapped to $missingPath"
    }

    private fun findLandlordRoutesWithoutActingMapping(): List<UnmappedRoute> {
        val scanner = ClassPathScanningCandidateComponentProvider(false)
        scanner.addIncludeFilter(AnnotationTypeFilter(PrsdbController::class.java))
        val controllers =
            scanner
                .findCandidateComponents("uk.gov.communities.prsdb.webapp")
                .map { Class.forName(it.beanClassName) }
        assertTrue(controllers.isNotEmpty(), "No @PrsdbController classes were found")

        return controllers.flatMap { controller ->
            val classPaths = pathsOf(AnnotatedElementUtils.findMergedAnnotation(controller, RequestMapping::class.java))
            controller.declaredMethods.flatMap { method ->
                val methodMapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping::class.java)
                if (methodMapping == null) {
                    emptyList()
                } else {
                    val paths =
                        classPaths.flatMap { classPath -> pathsOf(methodMapping).map { normalise(classPath + it) } }.toSet()
                    paths
                        .filter { isLandlordPath(it) && !isPermanentlyExcluded(it) }
                        .map { "/$SYSTEM_OPERATOR_PATH_SEGMENT$it" }
                        .filterNot { it in paths }
                        .map { UnmappedRoute(controller, method.name, it) }
                }
            }
        }
    }

    private fun pathsOf(mapping: RequestMapping?): List<String> = mapping?.path?.toList()?.ifEmpty { null } ?: listOf("")

    private fun normalise(path: String) = path.replace(Regex("/+"), "/").removeSuffix("/").ifEmpty { "/" }

    private fun isLandlordPath(path: String) = path.isAtOrUnder(LANDLORD_BASE_URL)

    private fun isPermanentlyExcluded(path: String) = PERMANENT_EXCLUSIONS.keys.any { path.isAtOrUnder(it) }

    private fun String.isAtOrUnder(route: String) = this == route || startsWith("$route/")

    companion object {
        private val PERMANENT_EXCLUSIONS =
            mapOf(
                LANDLORD_REGISTRATION_ROUTE to "The user isn't a landlord yet, and the ticket excludes landlord registration",
                ACCEPT_INVITATION_ROUTE to
                    "Accepting an organisation invitation is the invitee's own One Login action and casts the principal to OidcUser",
                "/$LANDLORD_PATH_SEGMENT/$LETTING_AGENT_PATH_SEGMENT" to
                    "Letting agent pages belong to the letting agent; the delegating landlord still reaches the property " +
                    "through the landlord property routes",
                ERROR_501_URL_ROUTE to "Failover test endpoint, not a landlord page",
                ERROR_502_URL_ROUTE to "Failover test endpoint, not a landlord page",
                ERROR_503_URL_ROUTE to "Failover test endpoint, not a landlord page",
                ERROR_504_URL_ROUTE to "Failover test endpoint, not a landlord page",
            )

        // TODO PDJB-1915: Remove each controller as it is mapped, then delete this list
        private val NOT_YET_MAPPED: Set<Class<*>> =
            setOf(
                AcceptOrRejectJointLandlordInvitationController::class.java,
                BetaFeedbackController::class.java,
                CancelJointLandlordInvitationController::class.java,
                CancelLettingAgentDelegationController::class.java,
                DeactivatePropertyController::class.java,
                DelegateToLettingAgentController::class.java,
                DeregisterLandlordController::class.java,
                DeregisterOrganisationalLandlordController::class.java,
                DeregisterPropertyController::class.java,
                InviteJointLandlordController::class.java,
                LandlordPrivacyNoticeController::class.java,
                LandlordUpdateCorrespondenceAddressController::class.java,
                LandlordUpdateCorrespondenceEmailController::class.java,
                LandlordUpdateElectricalSafetyController::class.java,
                LandlordUpdateEpcController::class.java,
                LandlordUpdateFurnishedStatusController::class.java,
                LandlordUpdateGasSafetyController::class.java,
                LandlordUpdateHouseholdsAndTenantsController::class.java,
                LandlordUpdateLicensingController::class.java,
                LandlordUpdateRentFrequencyAndAmountController::class.java,
                LandlordUpdateRentIncludesBillsController::class.java,
                LandlordUpdateTenancyDetailsController::class.java,
                LeavePropertyController::class.java,
                ReactivatePropertyController::class.java,
                RegisterPropertyController::class.java,
                SwitchToIndividualController::class.java,
                UpdateBedroomsController::class.java,
                UpdateFreeholdersController::class.java,
                UpdateOccupancyController::class.java,
                UpdateOwnershipController::class.java,
                UpdateOwnershipTypeController::class.java,
                UpdatePropertyManagerController::class.java,
                UpdateSuperiorLandlordsController::class.java,
            )
    }
}
