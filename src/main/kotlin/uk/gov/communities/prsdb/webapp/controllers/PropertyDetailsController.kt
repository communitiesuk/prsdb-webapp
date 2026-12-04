package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.context.MessageSource
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.servlet.ModelAndView
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import org.springframework.web.util.UriTemplate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AllowIfLandlord
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AvailableWhenFeatureEnabled
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.interceptors.BackLinkInterceptor.Companion.overrideBackLinkForUrl
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ASSOCIATED_PARTIES
import uk.gov.communities.prsdb.webapp.constants.COMPLIANCE_INFO_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.PEOPLE_RESPONSIBLE_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_DETAILS_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.REMOVE_EXPIRED_INVITE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.controllers.DelegateToLettingAgentController.Companion.getDelegateToLettingAgentPath
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.FreeholderSummaryCardHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.PropertyManagerSummaryCardHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.SuperiorLandlordSummaryCardHelper
import uk.gov.communities.prsdb.webapp.models.dataModels.ComplianceStatusDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.InvitationViewModelBuilder
import uk.gov.communities.prsdb.webapp.models.viewModels.TicketPanelLinkViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsLandlordViewModelBuilder
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsNotificationBannerViewModel.NotificationMessage
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsViewType
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.propertyComplianceViewModels.NotificationBannerViewModelService
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.propertyComplianceViewModels.PropertyComplianceViewModelFactory
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.PageViewAuditService
import uk.gov.communities.prsdb.webapp.services.PropertyComplianceService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService

enum class PropertyDetailsNonLandlordViewType(
    val dashboardUrl: String,
    val getLandlordDetailsPath: (landlordId: Long) -> String,
    val showsSystemOperatorNotes: Boolean,
) {
    LocalCouncilView(
        dashboardUrl = LOCAL_COUNCIL_DASHBOARD_URL,
        getLandlordDetailsPath = { LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(it) },
        showsSystemOperatorNotes = false,
    ),
    SystemOperatorView(
        dashboardUrl = SYSTEM_OPERATOR_DASHBOARD_URL,
        getLandlordDetailsPath = { LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(it) },
        showsSystemOperatorNotes = true,
    ),
}

@PrsdbController
@RequestMapping
class PropertyDetailsController(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val freeholderSummaryCardHelper: FreeholderSummaryCardHelper,
    private val superiorLandlordSummaryCardHelper: SuperiorLandlordSummaryCardHelper,
    private val propertyManagerSummaryCardHelper: PropertyManagerSummaryCardHelper,
    private val backLinkStorageService: BackUrlStorageService,
    private val propertyComplianceService: PropertyComplianceService,
    private val propertyComplianceViewModelFactory: PropertyComplianceViewModelFactory,
    private val notificationBannerViewModelService: NotificationBannerViewModelService,
    private val messageSource: MessageSource,
    private val jointLandlordInvitationService: JointLandlordInvitationService,
    private val userToLandlordService: UserToLandlordService,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
    private val pageViewAuditService: PageViewAuditService,
    // TODO PDJB-2016 and PDJB-2149: remove this once the ASSOCIATED_PARTIES and ACTIVE_INACTIVE flags are removed
    private val featureFlagManager: FeatureFlagManager,
) {
    @AllowIfLandlord
    @GetMapping(LANDLORD_PROPERTY_DETAILS_ROUTE, "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_PROPERTY_DETAILS_ROUTE")
    fun getPropertyDetails(
        @PathVariable propertyOwnershipId: Long,
    ): ModelAndView {
        // TODO PDJB-2149: Remove the ACTIVE_INACTIVE feature flag check when the flag is removed
        if (featureFlagManager.checkFeature(ACTIVE_INACTIVE) &&
            propertyOwnershipService.retrievePropertyOwnershipById(propertyOwnershipId) == null
        ) {
            return getDeactivatedPropertyDetails(propertyOwnershipId)
        }

        val propertyOwnership = propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(propertyOwnershipId)
        val modelAndView = buildLandlordPropertyDetailsModelAndView(propertyOwnership, PropertyDetailsViewType.LANDLORD)

        // TODO PDJB-2149: Remove the deregisterPropertyLink and flag attribute when the ACTIVE_INACTIVE flag is removed
        val deregisterPropertyLink = DeregisterPropertyController.getPropertyDeregistrationPath(propertyOwnershipId)
        modelAndView.addObject("deregisterPropertyLink", deregisterPropertyLink)
        modelAndView.addObject("isActiveInactiveEnabled", featureFlagManager.checkFeature(ACTIVE_INACTIVE))
        modelAndView.addObject(
            "deactivatePropertyLink",
            DeactivatePropertyController.getPropertyDeactivationPath(propertyOwnershipId),
        )
        val lettingAgentAccess = propertyOwnershipService.getLettingAgentAccess(propertyOwnershipId)
        modelAndView.addObject("delegatesToLettingAgent", lettingAgentAccess != null)
        modelAndView.addObject("propertyIsOccupied", propertyOwnership.isOccupied)
        if (propertyOwnership.isOccupied) {
            if (lettingAgentAccess != null) {
                modelAndView.addObject("lettingAgentEmail", lettingAgentAccess.invitedEmail)
                modelAndView.addObject(
                    "lettingAgentPanelLink",
                    TicketPanelLinkViewModel(
                        text = "propertyDetails.lettingAgentPanel.cancelDelegation.link",
                        url = CancelLettingAgentDelegationController.getRemoveLettingAgentPath(propertyOwnershipId),
                    ),
                )
            } else {
                modelAndView.addObject(
                    "lettingAgentPanelLink",
                    TicketPanelLinkViewModel(
                        text = "propertyDetails.lettingAgentPanel.delegateToLettingAgent.link",
                        url = getDelegateToLettingAgentPath(propertyOwnershipId),
                    ),
                )
            }
        }
        if (propertyOwnership.markedJointLandlord && propertyOwnership.landlords.size == 1) {
            modelAndView.addObject(
                "switchToIndividualLink",
                SwitchToIndividualController.getSwitchToIndividualFirstStepPath(propertyOwnershipId),
            )
        }

        modelAndView.addObject(
            "inviteJointLandlordUrl",
            InviteJointLandlordController.getInviteJointLandlordFirstStepPath(propertyOwnershipId),
        )

        modelAndView.addObject("markedJointLandlord", propertyOwnership.markedJointLandlord)

        val (pendingInvitations, expiredInvitations) =
            jointLandlordInvitationService
                .getPendingAndExpiredInvitations(propertyOwnership)
                .let { (pending, expired) ->
                    Pair(
                        pending.map { InvitationViewModelBuilder.buildPendingViewModel(it) },
                        expired.map { InvitationViewModelBuilder.buildExpiredViewModel(it) },
                    )
                }
        modelAndView.addObject("pendingInvitations", pendingInvitations)
        modelAndView.addObject("expiredInvitations", expiredInvitations)

        return modelAndView
    }

    private fun getDeactivatedPropertyDetails(propertyOwnershipId: Long): ModelAndView {
        val propertyOwnership = propertyOwnershipService.getInactivePropertyOwnershipForCurrentLandlord(propertyOwnershipId)
        val modelAndView = buildLandlordPropertyDetailsModelAndView(propertyOwnership, PropertyDetailsViewType.DEACTIVATED_LANDLORD)

        modelAndView.addObject(
            "reactivatePropertyUrl",
            ReactivatePropertyController.getPropertyReactivationPath(propertyOwnershipId),
        )

        return modelAndView
    }

    private fun buildLandlordPropertyDetailsModelAndView(
        propertyOwnership: PropertyOwnership,
        viewType: PropertyDetailsViewType,
    ): ModelAndView {
        val isDeactivated = viewType == PropertyDetailsViewType.DEACTIVATED_LANDLORD

        val propertyCompliance =
            propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)
                ?: throw PrsdbWebException("Property ownership ${propertyOwnership.id} does not have a compliance record")
        val complianceStatus = propertyComplianceService.getComplianceStatus(propertyCompliance)

        pageViewAuditService.recordLandlordView(PageViewRecordType.PROPERTY, propertyOwnership.id)

        val propertyDetails =
            PropertyDetailsViewModel(
                propertyOwnership = propertyOwnership,
                viewType = viewType,
                messageSource = messageSource,
                associatedPartiesEnabled = featureFlagManager.checkFeature(ASSOCIATED_PARTIES),
            )

        val propertyComplianceDetails =
            propertyComplianceViewModelFactory.create(
                propertyCompliance = propertyCompliance,
                complianceStatus = complianceStatus,
                viewType = viewType,
                propertyOwnershipId = propertyOwnership.id,
            )

        val modelAndView = ModelAndView(PROPERTY_DETAILS_VIEW)
        modelAndView.addObject("propertyDetails", propertyDetails)
        modelAndView.addAllObjects(associatedPartySummaryCards(propertyOwnership, propertyDetails))
        modelAndView.addObject("complianceDetails", propertyComplianceDetails)
        modelAndView.addObject("complianceInfoTabId", COMPLIANCE_INFO_FRAGMENT)
        modelAndView.addObject("isDeactivated", isDeactivated)
        // The notification banner prompts for actions that a deactivated record can't take
        if (!isDeactivated) {
            modelAndView.addObject(
                "notificationBanner",
                buildNotificationBanner(isLandlordView = true, propertyDetails, complianceStatus),
            )
        }

        val landlordSummaryCards =
            PropertyDetailsLandlordViewModelBuilder.buildSummaryCards(
                propertyOwnership.landlords,
                userToLandlordService.getCurrentLandlordForUser(),
                propertyOwnership.id,
                isReadOnly = isDeactivated,
            )
        modelAndView.addObject("landlordSummaryCards", landlordSummaryCards)
        modelAndView.addObject("landlordCount", propertyOwnership.landlords.size)
        modelAndView.addObject("isLandlordView", true)
        modelAndView.addObject("backUrl", LANDLORD_DASHBOARD_URL)

        return modelAndView
    }

    // TODO: PDJB-1060: We should not be using a GET for editing actions. Replace with a confirmation page.PDJB
    @AllowIfLandlord
    @GetMapping(REMOVE_EXPIRED_INVITE_ROUTE, "/$SYSTEM_OPERATOR_PATH_SEGMENT$REMOVE_EXPIRED_INVITE_ROUTE")
    fun removeExpiredInvite(
        @PathVariable propertyOwnershipId: Long,
        @PathVariable invitationId: Long,
        redirectAttributes: RedirectAttributes,
    ): String {
        jointLandlordInvitationService.hideExpiredInvitation(invitationId)
        redirectAttributes.addFlashAttribute("inviteRemoved", true)
        val propertyDetailsPath = actingAsLandlordSessionService.getLandlordPathForCurrentUser(getPropertyDetailsPath(propertyOwnershipId))
        return "redirect:$propertyDetailsPath#$PEOPLE_RESPONSIBLE_FRAGMENT"
    }

    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @GetMapping(LOCAL_COUNCIL_PROPERTY_DETAILS_ROUTE)
    fun getPropertyDetailsLocalCouncilView(
        @PathVariable propertyOwnershipId: Long,
        model: Model,
    ): String {
        val propertyOwnership =
            propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(propertyOwnershipId)

        return buildLocalCouncilOrSystemOperatorViewOfPropertyDetails(
            propertyOwnership,
            model,
            PropertyDetailsNonLandlordViewType.LocalCouncilView,
        )
    }

    @PreAuthorize("hasRole('SYSTEM_OPERATOR')")
    @GetMapping(SYSTEM_OPERATOR_PROPERTY_DETAILS_ROUTE)
    // TODO PDJB-2288: Remove this annotation when the ACT_AS_LANDLORD flag is removed
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    fun getPropertyDetailsSystemOperatorView(
        @PathVariable propertyOwnershipId: Long,
        model: Model,
    ): String {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnershipRegardlessOfActiveStatus(propertyOwnershipId)

        return buildLocalCouncilOrSystemOperatorViewOfPropertyDetails(
            propertyOwnership,
            model,
            PropertyDetailsNonLandlordViewType.SystemOperatorView,
        )
    }

    private fun buildLocalCouncilOrSystemOperatorViewOfPropertyDetails(
        propertyOwnership: PropertyOwnership,
        model: Model,
        viewType: PropertyDetailsNonLandlordViewType,
    ): String {
        val propertyOwnershipId = propertyOwnership.id
        val isDeactivated = !propertyOwnership.isActive

        val backUrlKey = backLinkStorageService.storeCurrentUrlReturningKey(PEOPLE_RESPONSIBLE_FRAGMENT)

        val propertyCompliance =
            propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnershipId)
                ?: throw PrsdbWebException("Property ownership $propertyOwnershipId does not have a compliance record")
        val complianceStatus = propertyComplianceService.getComplianceStatus(propertyCompliance)

        when (viewType) {
            PropertyDetailsNonLandlordViewType.LocalCouncilView -> {
                pageViewAuditService.recordLocalCouncilUserView(PageViewRecordType.PROPERTY, propertyOwnershipId)
            }

            PropertyDetailsNonLandlordViewType.SystemOperatorView -> {
                pageViewAuditService.recordSystemOperatorView(PageViewRecordType.PROPERTY, propertyOwnershipId)
            }
        }

        val propertyDetails =
            PropertyDetailsViewModel(
                propertyOwnership = propertyOwnership,
                viewType = PropertyDetailsViewType.LOCAL_COUNCIL,
                messageSource = messageSource,
                associatedPartiesEnabled = featureFlagManager.checkFeature(ASSOCIATED_PARTIES),
                withSystemOperatorNotes = viewType.showsSystemOperatorNotes,
            )

        val landlordSummaryCards =
            PropertyDetailsLandlordViewModelBuilder.buildLocalCouncilSummaryCards(
                propertyOwnership.landlords,
                landlordDetailsUrlProvider = { landlord ->
                    viewType.getLandlordDetailsPath(landlord.id).overrideBackLinkForUrl(backUrlKey)
                },
            )
        model.addAttribute("landlordSummaryCards", landlordSummaryCards)
        model.addAttribute("landlordCount", propertyOwnership.landlords.size)

        val (pendingInvitations, expiredInvitations) =
            jointLandlordInvitationService
                .getPendingAndExpiredInvitations(propertyOwnership)
                .let { (pending, expired) ->
                    Pair(
                        pending.map { InvitationViewModelBuilder.buildPendingViewModel(it) },
                        expired.map { InvitationViewModelBuilder.buildExpiredViewModel(it) },
                    )
                }
        model.addAttribute("pendingInvitations", pendingInvitations)
        model.addAttribute("expiredInvitations", expiredInvitations)

        val propertyComplianceDetails =
            propertyComplianceViewModelFactory.create(
                propertyCompliance = propertyCompliance,
                complianceStatus = complianceStatus,
                viewType = PropertyDetailsViewType.LOCAL_COUNCIL,
                propertyOwnershipId = propertyOwnershipId,
            )

        model.addAttribute("propertyDetails", propertyDetails)
        model.addAllAttributes(associatedPartySummaryCards(propertyOwnership, propertyDetails))
        model.addAttribute("complianceDetails", propertyComplianceDetails)
        model.addAttribute("complianceInfoTabId", COMPLIANCE_INFO_FRAGMENT)
        model.addAttribute("isDeactivated", isDeactivated)
        // The notification banner prompts for actions that a deactivated record can't take
        if (!isDeactivated) {
            model.addAttribute(
                "notificationBanner",
                buildNotificationBanner(isLandlordView = false, propertyDetails, complianceStatus),
            )
        }
        model.addAttribute("isLandlordView", false)
        model.addAttribute("backUrl", viewType.dashboardUrl)

        return PROPERTY_DETAILS_VIEW
    }

    private fun associatedPartySummaryCards(
        propertyOwnership: PropertyOwnership,
        propertyDetails: PropertyDetailsViewModel,
    ): Map<String, Any> =
        buildMap {
            if (propertyDetails.showFreeholderSection) {
                put(
                    "freeholderSummaryCards",
                    freeholderSummaryCardHelper.getSummaryCards(
                        propertyOwnership.freeholders,
                        propertyDetails.unknownFreeholderBodyTextKey,
                    ),
                )
            }
            if (propertyDetails.showSuperiorLandlordSection) {
                put(
                    "superiorLandlordSummaryCards",
                    superiorLandlordSummaryCardHelper.getSummaryCards(
                        propertyOwnership.superiorLandlords,
                        propertyDetails.unknownSuperiorLandlordBodyTextKey,
                    ),
                )
            }
            // TODO PDJB-2016: Remove the showPropertyManagerSection guard when the ASSOCIATED_PARTIES flag is removed
            if (propertyDetails.showPropertyManagerSection) {
                propertyOwnership.propertyManager?.let {
                    put("propertyManagerSummaryCard", propertyManagerSummaryCardHelper.getSummaryCard(it))
                }
            }
        }

    private fun buildNotificationBanner(
        isLandlordView: Boolean,
        propertyDetails: PropertyDetailsViewModel,
        complianceStatus: ComplianceStatusDataModel,
    ): List<NotificationMessage> =
        notificationBannerViewModelService
            .getPropertyDetailsNotificationBanner(
                complianceStatus = complianceStatus,
                isLandlordView = isLandlordView,
                isOccupied = propertyDetails.isOccupied,
                isLicensingProvideLater = propertyDetails.isLicensingProvideLater,
                isTenancyProvideLater = propertyDetails.isTenancyProvideLater,
            ).messages

    companion object {
        const val PROPERTY_DETAILS_VIEW = "propertyDetailsView"

        const val LANDLORD_PROPERTY_DETAILS_ROUTE = "/$LANDLORD_PATH_SEGMENT/$PROPERTY_DETAILS_SEGMENT/{propertyOwnershipId}"
        const val REMOVE_EXPIRED_INVITE_ROUTE = "$LANDLORD_PROPERTY_DETAILS_ROUTE/$REMOVE_EXPIRED_INVITE_PATH_SEGMENT/{invitationId}"

        const val LOCAL_COUNCIL_PROPERTY_DETAILS_ROUTE = "/$LOCAL_COUNCIL_PATH_SEGMENT/$PROPERTY_DETAILS_SEGMENT/{propertyOwnershipId}"

        const val SYSTEM_OPERATOR_PROPERTY_DETAILS_ROUTE =
            "/$SYSTEM_OPERATOR_PATH_SEGMENT/$PROPERTY_DETAILS_SEGMENT/{propertyOwnershipId}"

        fun getPropertyDetailsPath(propertyOwnershipId: Long): String =
            UriTemplate(LANDLORD_PROPERTY_DETAILS_ROUTE).expand(propertyOwnershipId).toASCIIString()

        fun getPropertyDetailsForLocalCouncilUserPath(propertyOwnershipId: Long): String =
            UriTemplate(LOCAL_COUNCIL_PROPERTY_DETAILS_ROUTE).expand(propertyOwnershipId).toASCIIString()

        fun getPropertyDetailsForSystemOperatorPath(propertyOwnershipId: Long): String =
            UriTemplate(SYSTEM_OPERATOR_PROPERTY_DETAILS_ROUTE).expand(propertyOwnershipId).toASCIIString()

        fun getPropertyCompliancePath(propertyOwnershipId: Long): String =
            UriTemplate("$LANDLORD_PROPERTY_DETAILS_ROUTE#$COMPLIANCE_INFO_FRAGMENT").expand(propertyOwnershipId).toASCIIString()

        fun getRemoveExpiredInvitePath(
            propertyOwnershipId: Long,
            invitationId: Long,
        ): String = UriTemplate(REMOVE_EXPIRED_INVITE_ROUTE).expand(propertyOwnershipId, invitationId).toASCIIString()
    }
}
