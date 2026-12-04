package uk.gov.communities.prsdb.webapp.controllers

import kotlinx.datetime.toKotlinInstant
import org.springframework.context.MessageSource
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriTemplate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AllowIfLandlord
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AvailableWhenFeatureEnabled
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.interceptors.BackLinkInterceptor.Companion.overrideBackLinkForUrl
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.DEACTIVATED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_DETAILS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.REGISTERED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.UPDATE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.models.dataModels.EntityLastModifiedBy
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.InactiveLandlordNotificationBannerViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.LandlordViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.OrgLandlordViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.OrganisationalLandlordContactsViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordService
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.LandlordActiveStatusService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.OrganisationPermissionsProvider
import uk.gov.communities.prsdb.webapp.services.PageViewAuditService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.services.UsersIncompletePropertyService

enum class LandlordDetailsViewType {
    LocalCouncilView,
    SystemOperatorView,
}

@PrsdbController
@RequestMapping
class LandlordDetailsController(
    private val landlordService: LandlordService,
    private val propertyOwnershipService: PropertyOwnershipService,
    private val backUrlStorageService: BackUrlStorageService,
    private val userToLandlordService: UserToLandlordService,
    private val organisationPermissionsProvider: OrganisationPermissionsProvider,
    private val messageSource: MessageSource,
    private val featureFlagManager: FeatureFlagManager,
    private val usersIncompletePropertyService: UsersIncompletePropertyService,
    private val landlordActiveStatusService: LandlordActiveStatusService,
    private val actingAsLandlordService: ActingAsLandlordService,
    private val pageViewAuditService: PageViewAuditService,
) {
    @AllowIfLandlord
    @GetMapping(LANDLORD_DETAILS_FOR_LANDLORD_ROUTE, "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_DETAILS_FOR_LANDLORD_ROUTE")
    fun getUserLandlordDetails(model: Model): String {
        val landlord = userToLandlordService.getCurrentLandlordForUser()
        pageViewAuditService.recordLandlordView(PageViewRecordType.LANDLORD, landlord.id)

        return when (landlord) {
            is OrganisationalLandlord -> {
                getOrgLandlordDetails(landlord, model)
            }

            is IndividualLandlord -> {
                getIndividualLandlordDetails(landlord, model)
            }

            else -> {
                throw IllegalArgumentException("Unknown landlord type")
            }
        }
    }

    private fun getIndividualLandlordDetails(
        landlord: IndividualLandlord,
        model: Model,
    ): String {
        val isInactiveVariant = landlordActiveStatusService.isLandlordInactive(landlord)
        val landlordViewModel = LandlordViewModel(landlord, withChangeLinks = !isInactiveVariant)

        model.addAttribute("landlord", landlordViewModel)

        addUserLandlordDetailsSharedAttributes(landlord, model)
        model.addDeleteLandlordUrlAttributes(DeregisterLandlordController.LANDLORD_DEREGISTRATION_PATH)

        if (isInactiveVariant) {
            addInactiveLandlordBannerDetails(landlord, model)
        }

        return "individualLandlordDetailsView"
    }

    private fun getOrgLandlordDetails(
        orgLandlord: OrganisationalLandlord,
        model: Model,
    ): String {
        val canPerformOrgAdminActions = organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()
        val isInactiveVariant = landlordActiveStatusService.isLandlordInactive(orgLandlord)
        val canChangeRecord = canPerformOrgAdminActions && !isInactiveVariant

        model.addAttribute(
            "orgLandlord",
            OrgLandlordViewModel(orgLandlord, messageSource, withChangeLinks = canChangeRecord),
        )
        model.addAttribute(
            "orgLandlordContacts",
            OrganisationalLandlordContactsViewModel(
                orgLandlord,
                orgLandlord.governingBodyMembers,
                withChangeLinks = canChangeRecord,
            ),
        )
        model.addAttribute("isLandlordView", true)

        addUserLandlordDetailsSharedAttributes(orgLandlord, model)
        model.addDeleteLandlordUrlAttributes(
            DeregisterOrganisationalLandlordController.ORGANISATIONAL_LANDLORD_DEREGISTRATION_PATH,
            canPerformOrgAdminActions,
        )

        if (isInactiveVariant) {
            addInactiveLandlordBannerDetails(orgLandlord, model)
        }

        return "orgLandlordDetailsView"
    }

    private fun addInactiveLandlordBannerDetails(
        landlord: Landlord,
        model: Model,
    ) {
        model.addAttribute(
            "inactiveLandlordNotificationBannerViewModel",
            InactiveLandlordNotificationBannerViewModel(
                isOrganisation = landlord is OrganisationalLandlord,
                hasDeactivatedProperties = propertyOwnershipService.doesLandlordHaveDeactivatedProperties(landlord),
                hasIncompleteProperties = usersIncompletePropertyService.getCurrentUsersIncompletePropertiesCount() > 0,
            ),
        )
        model.addAttribute(
            "deactivatedPropertiesUrl",
            "$LANDLORD_DETAILS_FOR_LANDLORD_ROUTE#$DEACTIVATED_PROPERTIES_FRAGMENT",
        )
        model.addAttribute("viewIncompletePropertiesUrl", LandlordController.INCOMPLETE_PROPERTIES_URL)
    }

    private fun addUserLandlordDetailsSharedAttributes(
        landlord: Landlord,
        model: Model,
    ) {
        // TODO PDJB-2149: Remove this check, the else branch and the isActiveInactiveEnabled attribute when the
        //  ACTIVE_INACTIVE feature flag is removed, and always use ACTIVE_PROPERTIES_FRAGMENT
        val isActiveInactiveEnabled = featureFlagManager.checkFeature(ACTIVE_INACTIVE)
        model.addAttribute("isActiveInactiveEnabled", isActiveInactiveEnabled)
        val propertiesTabId =
            if (isActiveInactiveEnabled) {
                model.addAttribute("activePropertiesTabId", ACTIVE_PROPERTIES_FRAGMENT)
                model.addAttribute("deactivatedPropertiesTabId", DEACTIVATED_PROPERTIES_FRAGMENT)
                model.addAttribute(
                    "deactivatedPropertiesList",
                    propertyOwnershipService.getDeactivatedPropertiesForLandlordUser(
                        landlord,
                        currentUrlFragment = DEACTIVATED_PROPERTIES_FRAGMENT,
                    ),
                )
                ACTIVE_PROPERTIES_FRAGMENT
            } else {
                model.addAttribute("registeredPropertiesTabId", REGISTERED_PROPERTIES_FRAGMENT)
                REGISTERED_PROPERTIES_FRAGMENT
            }

        val activePropertiesList =
            propertyOwnershipService.getActivePropertiesForLandlordUser(
                landlord,
                currentUrlFragment = propertiesTabId,
            )
        model.addAttribute("activePropertiesList", activePropertiesList)

        val backUrlKey = backUrlStorageService.storeCurrentUrlReturningKey(propertiesTabId)
        model.addAttribute(
            "registerPropertyUrl",
            RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE.overrideBackLinkForUrl(backUrlKey),
        )
        model.addAttribute("backUrl", LANDLORD_DASHBOARD_URL)
    }

    // TODO PDJB-2149: Remove this function and all calls to it when the ACTIVE_INACTIVE feature flag is removed
    private fun Model.addDeleteLandlordUrlAttributes(
        url: String,
        canEdit: Boolean = true,
    ) {
        if (!featureFlagManager.checkFeature(ACTIVE_INACTIVE) && canEdit) {
            addAttribute("deleteLandlordRecordUrl", url)
        }
    }

    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @GetMapping(LANDLORD_DETAILS_FOR_LOCAL_COUNCIL_USER_ROUTE)
    fun getLandlordDetails(
        @PathVariable id: Long,
        model: Model,
    ): String = getLocalCouncilViewOfLandlordDetails(id, model, LandlordDetailsViewType.LocalCouncilView)

    @PreAuthorize("hasRole('SYSTEM_OPERATOR')")
    @GetMapping(LANDLORD_DETAILS_FOR_SYSTEM_OPERATOR_ROUTE)
    // TODO PDJB-2288: Remove this annotation when the ACT_AS_LANDLORD flag is removed
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    fun getLandlordDetailsAsSystemOperator(
        @PathVariable id: Long,
        model: Model,
    ): String = getLocalCouncilViewOfLandlordDetails(id, model, LandlordDetailsViewType.SystemOperatorView)

    private fun getLocalCouncilViewOfLandlordDetails(
        id: Long,
        model: Model,
        viewType: LandlordDetailsViewType,
    ): String {
        val landlord =
            landlordService.retrieveLandlordById(id)
                ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Landlord $id not found")

        when (viewType) {
            LandlordDetailsViewType.LocalCouncilView -> {
                pageViewAuditService.recordLocalCouncilUserView(PageViewRecordType.LANDLORD, landlord.id)
            }

            LandlordDetailsViewType.SystemOperatorView -> {
                pageViewAuditService.recordSystemOperatorView(PageViewRecordType.LANDLORD, landlord.id)
            }
        }

        return when (landlord) {
            is OrganisationalLandlord -> {
                getLocalCouncilOrgLandlordDetails(landlord, model, viewType)
            }

            is IndividualLandlord -> {
                getLocalCouncilIndividualLandlordDetails(landlord, model, viewType)
            }

            else -> {
                throw IllegalArgumentException("Unknown landlord type")
            }
        }
    }

    private fun getLocalCouncilIndividualLandlordDetails(
        landlord: IndividualLandlord,
        model: Model,
        viewType: LandlordDetailsViewType,
    ): String {
        val lastModifiedDate = DateTimeHelper.getDateInUK(landlord.getMostRecentlyUpdated().toKotlinInstant())

        model.addAttribute("lastModifiedDate", lastModifiedDate)
        when (val lastModifiedBy = landlordService.getLastModifiedBy(landlord)) {
            is EntityLastModifiedBy.Landlord -> model.addAttribute("lastModifiedByLandlordName", lastModifiedBy.name)
            EntityLastModifiedBy.SystemOperator -> model.addAttribute("lastModifiedBySystemOperator", true)
        }
        model.addAttribute(
            "landlord",
            LandlordViewModel(
                landlord,
                withChangeLinks = false,
                withSystemOperatorNotes = viewType == LandlordDetailsViewType.SystemOperatorView,
            ),
        )
        if (viewType == LandlordDetailsViewType.SystemOperatorView && actingAsLandlordService.canActAsLandlord(landlord)) {
            model.addAttribute("actAsLandlordUrl", ActingAsLandlordController.getActAsLandlordPath(landlord.id))
        }

        addLocalCouncilLandlordDetailsSharedAttributes(landlord.id, model, viewType)

        return "localCouncilLandlordDetailsView"
    }

    private fun getLocalCouncilOrgLandlordDetails(
        orgLandlord: OrganisationalLandlord,
        model: Model,
        viewType: LandlordDetailsViewType,
    ): String {
        model.addAttribute(
            "orgLandlord",
            OrgLandlordViewModel(
                orgLandlord,
                messageSource,
                withChangeLinks = false,
                withSystemOperatorNotes = viewType == LandlordDetailsViewType.SystemOperatorView,
            ),
        )
        model.addAttribute(
            "orgLandlordContacts",
            OrganisationalLandlordContactsViewModel(orgLandlord, orgLandlord.governingBodyMembers, withChangeLinks = false),
        )
        model.addAttribute("isLandlordView", false)
        model.addAttribute("title", "landlordDetails.localCouncilView.pageTitle")
        // TODO PDJB-1828: Remove the feature flag check when the MULTI_USER_ORGANISATIONS flag is removed
        if (viewType == LandlordDetailsViewType.SystemOperatorView && featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)) {
            model.addAttribute("teamMembersUrl", SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(orgLandlord.id))
        }

        addLocalCouncilLandlordDetailsSharedAttributes(orgLandlord.id, model, viewType)

        return "orgLandlordDetailsView"
    }

    private fun addLocalCouncilLandlordDetailsSharedAttributes(
        landlordId: Long,
        model: Model,
        viewType: LandlordDetailsViewType,
    ) {
        model.addAttribute("registeredPropertiesTabId", REGISTERED_PROPERTIES_FRAGMENT)

        val registeredPropertiesList =
            propertyOwnershipService.getRegisteredPropertiesForLandlord(
                landlordId,
                currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                isSystemOperatorView = viewType == LandlordDetailsViewType.SystemOperatorView,
            )

        model.addAttribute("registeredPropertiesList", registeredPropertiesList)

        val backUrl = if (viewType == LandlordDetailsViewType.SystemOperatorView) SYSTEM_OPERATOR_DASHBOARD_URL else "/"
        model.addAttribute("backUrl", backUrl)
    }

    companion object {
        const val LANDLORD_DETAILS_FOR_LANDLORD_ROUTE = "/$LANDLORD_PATH_SEGMENT/$LANDLORD_DETAILS_PATH_SEGMENT"
        const val LANDLORD_DETAILS_FOR_LOCAL_COUNCIL_USER_ROUTE =
            "/$LOCAL_COUNCIL_PATH_SEGMENT/$LANDLORD_DETAILS_PATH_SEGMENT/{id}"
        const val LANDLORD_DETAILS_FOR_SYSTEM_OPERATOR_ROUTE =
            "/$SYSTEM_OPERATOR_PATH_SEGMENT/$LANDLORD_DETAILS_PATH_SEGMENT/{id}"
        const val ORGANISATION_CONTACTS_FRAGMENT = "organisation-contacts"
        const val UPDATE_ROUTE = "$LANDLORD_DETAILS_FOR_LANDLORD_ROUTE/$UPDATE_PATH_SEGMENT"

        fun getLandlordDetailsForLocalCouncilUserPath(landlordId: Long? = null): String =
            UriTemplate(LANDLORD_DETAILS_FOR_LOCAL_COUNCIL_USER_ROUTE)
                .expand(mapOf("id" to landlordId))
                .toASCIIString()

        fun getLandlordDetailsForSystemOperatorPath(landlordId: Long): String =
            UriTemplate(LANDLORD_DETAILS_FOR_SYSTEM_OPERATOR_ROUTE)
                .expand(mapOf("id" to landlordId))
                .toASCIIString()
    }
}
