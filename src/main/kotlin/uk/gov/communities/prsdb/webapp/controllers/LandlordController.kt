package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.constraints.Min
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AllowIfLandlord
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.DASHBOARD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.DEACTIVATED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.INCOMPLETE_PROPERTIES_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.OUTSTANDING_ACTIONS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.REGISTERED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.ACTING_AS_LANDLORD_BASE_URL
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_BASE_URL
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.PaginationViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.InactiveLandlordNotificationBannerViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.LandlordDashboardNotificationBannerViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.OutstandingActionViewModelBuilder
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.services.UsersIncompletePropertyService

@AllowIfLandlord
@PrsdbController
@RequestMapping(LANDLORD_BASE_URL, "/", ACTING_AS_LANDLORD_BASE_URL)
class LandlordController(
    private val userToLandlordService: UserToLandlordService,
    private val propertyOwnershipService: PropertyOwnershipService,
    private val usersIncompletePropertyService: UsersIncompletePropertyService,
    private val featureFlagManager: FeatureFlagManager,
    private val backUrlStorageService: BackUrlStorageService,
) {
    @GetMapping
    fun index(): CharSequence = "redirect:$LANDLORD_DASHBOARD_URL"

    @GetMapping("/$DASHBOARD_PATH_SEGMENT")
    fun landlordDashboard(model: Model): String {
        val landlord = userToLandlordService.getCurrentLandlordForUser()

        val numberOfIncompleteProperties =
            usersIncompletePropertyService.getCurrentUsersIncompletePropertiesCount()

        val landlordDashboardNotificationBannerViewModel =
            LandlordDashboardNotificationBannerViewModel(
                numberOfOutstandingActions = propertyOwnershipService.getNumberOfOutstandingActionsForLandlord(landlord),
            )

        model.addAttribute("landlordDashboardNotificationBannerViewModel", landlordDashboardNotificationBannerViewModel)
        // TODO PDJB-2149: Remove the ACTIVE_INACTIVE check when the flag is removed
        val showInactiveLandlordBanner = featureFlagManager.checkFeature(ACTIVE_INACTIVE) && !landlord.isActive
        model.addAttribute("showInactiveLandlordBanner", showInactiveLandlordBanner)
        if (showInactiveLandlordBanner) {
            model.addAttribute(
                "inactiveLandlordNotificationBannerViewModel",
                InactiveLandlordNotificationBannerViewModel(
                    isOrganisation = landlord is OrganisationalLandlord,
                    hasDeactivatedProperties = propertyOwnershipService.doesLandlordHaveDeactivatedProperties(landlord),
                    hasIncompleteProperties = numberOfIncompleteProperties > 0,
                ),
            )
            model.addAttribute(
                "deactivatedPropertiesUrl",
                "${LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE}#$DEACTIVATED_PROPERTIES_FRAGMENT",
            )
        }
        model.addAttribute("landlordName", landlord.name)
        model.addAttribute("lrn", RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber))

        model.addAttribute("registerPropertyUrl", RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE)
        model.addAttribute("viewIncompletePropertiesUrl", INCOMPLETE_PROPERTIES_URL)
        model.addAttribute("viewPropertiesUrl", landlordPropertiesUrl())
        model.addAttribute("viewLandlordRecordUrl", LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE)
        model.addAttribute("outstandingActionsUrl", OUTSTANDING_ACTIONS_URL)

        return "landlordDashboard"
    }

    private fun landlordPropertiesUrl(): String {
        // TODO PDJB-2149: Always use ACTIVE_PROPERTIES_FRAGMENT when the ACTIVE_INACTIVE feature flag is removed
        val propertiesFragment =
            if (featureFlagManager.checkFeature(ACTIVE_INACTIVE)) ACTIVE_PROPERTIES_FRAGMENT else REGISTERED_PROPERTIES_FRAGMENT
        return "${LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE}#$propertiesFragment"
    }

    @GetMapping("/$OUTSTANDING_ACTIONS_PATH_SEGMENT")
    fun getOutstandingActions(
        model: Model,
        @RequestParam(value = "page", required = false) @Min(1) page: Int = 1,
        request: HttpServletRequest,
    ): String {
        val landlord = userToLandlordService.getCurrentLandlordForUser()
        val pagedOutstandingActions =
            propertyOwnershipService.getOutstandingActionsForLandlord(landlord, page - 1)

        if (pagedOutstandingActions.totalPages != 0 && pagedOutstandingActions.totalPages < page) {
            return "redirect:$OUTSTANDING_ACTIONS_URL"
        }

        val backUrlKey = backUrlStorageService.storeCurrentUrlReturningKey()
        val outstandingActions =
            pagedOutstandingActions.content.map {
                OutstandingActionViewModelBuilder.fromDataModel(it, backUrlKey)
            }

        model.addAttribute("outstandingActions", outstandingActions)
        model.addAttribute("paginationViewModel", PaginationViewModel(page, pagedOutstandingActions.totalPages, request))
        model.addAttribute("backUrl", LANDLORD_DASHBOARD_URL)

        return "outstandingActions"
    }

    companion object {
        const val LANDLORD_DASHBOARD_URL = "/$LANDLORD_PATH_SEGMENT/$DASHBOARD_PATH_SEGMENT"
        const val LANDLORD_BASE_URL = "/$LANDLORD_PATH_SEGMENT"
        const val ACTING_AS_LANDLORD_BASE_URL = "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_BASE_URL"
        const val ACTING_AS_LANDLORD_DASHBOARD_URL = "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_DASHBOARD_URL"
        const val INCOMPLETE_PROPERTIES_URL = "/$LANDLORD_PATH_SEGMENT/$INCOMPLETE_PROPERTIES_PATH_SEGMENT"

        const val OUTSTANDING_ACTIONS_URL = "/$LANDLORD_PATH_SEGMENT/$OUTSTANDING_ACTIONS_PATH_SEGMENT"
    }
}
