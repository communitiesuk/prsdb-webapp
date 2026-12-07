package uk.gov.communities.prsdb.webapp.controllers

import kotlinx.datetime.toJavaLocalDate
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.servlet.ModelAndView
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.INDIVIDUAL_LANDLORD_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.ORG_LANDLORD_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.REGISTER_LANDLORD_JOURNEY_URL
import uk.gov.communities.prsdb.webapp.constants.START_PAGE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.LandlordType
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.helpers.LandlordScheduledDeactivationDateHelper
import uk.gov.communities.prsdb.webapp.journeys.FormData
import uk.gov.communities.prsdb.webapp.journeys.JourneyStepDispatcher
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.LandlordRegistrationJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.services.UserRolesService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import java.security.Principal

@PrsdbController
@RequestMapping(LANDLORD_REGISTRATION_ROUTE)
class RegisterLandlordController(
    private val landlordRegistrationJourneyFactory: LandlordRegistrationJourneyFactory,
    private val userToLandlordService: UserToLandlordService,
    private val userRolesService: UserRolesService,
    private val featureFlagManager: FeatureFlagManager,
) {
    @GetMapping
    fun redirectToStart(): String = "redirect:$LANDLORD_REGISTRATION_START_PAGE_ROUTE"

    @GetMapping("/$START_PAGE_PATH_SEGMENT")
    fun getStart(model: Model): CharSequence {
        model.addAttribute("registerAsALandlordFirstStepRoute", "$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}")
        return "registerAsALandlord"
    }

    @GetMapping("/{*stepPath}")
    fun getJourneyStep(
        @PathVariable stepPath: String,
        principal: Principal,
    ): ModelAndView =
        redirectToDashboardIfAlreadyLandlord(principal) {
            dispatchJourneyStep(stepPath, principal) { getStepModelAndView() }
        }

    @PostMapping("/{*stepPath}")
    fun postJourneyData(
        @PathVariable stepPath: String,
        @RequestParam formData: FormData,
        principal: Principal,
    ): ModelAndView =
        redirectToDashboardIfAlreadyLandlord(principal) {
            dispatchJourneyStep(stepPath, principal) { postStepModelAndView(formData) }
        }

    // This follows very similar logic to RegisterAssistedLandlordController, and must be kept in sync with it.
    @GetMapping("/$CONFIRMATION_PATH_SEGMENT")
    fun getConfirmation(model: Model): String {
        val landlord = userToLandlordService.getCurrentLandlordForUser()

        model.addAttribute(
            "registrationNumber",
            RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
        )
        model.addAttribute("dashboardUrl", LANDLORD_DASHBOARD_URL)

        val isOrganisation = landlord.landlordType == LandlordType.ORGANISATION
        model.addAttribute("isOrganisation", isOrganisation)

        // TODO PDJB-2149: Remove the ACTIVE_INACTIVE feature flag check and always add the scheduled deactivation date
        if (featureFlagManager.checkFeature(ACTIVE_INACTIVE)) {
            val scheduledDeactivationDate =
                LandlordScheduledDeactivationDateHelper.getScheduledDeactivationDateFromCreatedDate(landlord.createdDate)
            model.addAttribute("scheduledDeactivationDate", scheduledDeactivationDate.toJavaLocalDate())
        }

        val surveyUrl =
            if (isOrganisation) {
                ORG_LANDLORD_REGISTRATION_SURVEY_URL
            } else {
                INDIVIDUAL_LANDLORD_REGISTRATION_SURVEY_URL
            }
        model.addAttribute("landlordRegistrationSurveyUrl", surveyUrl)

        // TODO PDJB-1828 remove this and set showOrgAdminContent to isOrganisation
        val showOrgAdminContent = isOrganisation && featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)
        model.addAttribute("showOrgAdminContent", showOrgAdminContent)

        return "registerAsALandlordConfirmation"
    }

    private fun redirectToDashboardIfAlreadyLandlord(
        principal: Principal,
        handleRequest: () -> ModelAndView,
    ): ModelAndView =
        if (userRolesService.getUserHasLandlordRole(principal.name)) {
            ModelAndView("redirect:$LANDLORD_DASHBOARD_URL")
        } else {
            handleRequest()
        }

    private fun dispatchJourneyStep(
        stepPath: String,
        principal: Principal,
        dispatch: StepLifecycleOrchestrator.() -> ModelAndView,
    ): ModelAndView =
        JourneyStepDispatcher.handleInitialisableRequest(
            stepPath,
            { landlordRegistrationJourneyFactory.createJourneySteps() },
            { landlordRegistrationJourneyFactory.initializeJourneyState(principal) },
            dispatch,
        )

    companion object {
        const val LANDLORD_REGISTRATION_ROUTE = "/$LANDLORD_PATH_SEGMENT/$REGISTER_LANDLORD_JOURNEY_URL"

        const val LANDLORD_REGISTRATION_START_PAGE_ROUTE = "$LANDLORD_REGISTRATION_ROUTE/$START_PAGE_PATH_SEGMENT"

        const val LANDLORD_REGISTRATION_CONFIRMATION_ROUTE = "$LANDLORD_REGISTRATION_ROUTE/$CONFIRMATION_PATH_SEGMENT"
    }
}
