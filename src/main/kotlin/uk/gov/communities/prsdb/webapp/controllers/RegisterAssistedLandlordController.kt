package uk.gov.communities.prsdb.webapp.controllers

import kotlinx.datetime.toJavaLocalDate
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.ModelAndView
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AvailableWhenFeatureEnabled
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.INDIVIDUAL_LANDLORD_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.REGISTER_ASSISTED_LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.helpers.LandlordScheduledDeactivationDateHelper
import uk.gov.communities.prsdb.webapp.journeys.FormData
import uk.gov.communities.prsdb.webapp.journeys.JourneyStepDispatcher
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.AssistedLandlordRegistrationJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.services.AssistedLandlordRegistrationConfirmationService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import java.security.Principal

// TODO PDJB-2288: Remove references to ACT_AS_LANDLORD flag once this feature has been released
@PrsdbController
@PreAuthorize("hasRole('SYSTEM_OPERATOR')")
@RequestMapping(ASSISTED_LANDLORD_REGISTRATION_ROUTE)
class RegisterAssistedLandlordController(
    private val journeyFactory: AssistedLandlordRegistrationJourneyFactory,
    private val confirmationService: AssistedLandlordRegistrationConfirmationService,
    private val landlordService: LandlordService,
    private val featureFlagManager: FeatureFlagManager,
) {
    @GetMapping
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    fun index(): String = "redirect:$ASSISTED_LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}"

    @GetMapping("/{*stepPath}")
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    fun getJourneyStep(
        @PathVariable stepPath: String,
        principal: Principal,
    ): ModelAndView = dispatch(stepPath, principal) { getStepModelAndView() }

    @PostMapping("/{*stepPath}")
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    fun postJourneyData(
        @PathVariable stepPath: String,
        @RequestParam formData: FormData,
        principal: Principal,
    ): ModelAndView = dispatch(stepPath, principal) { postStepModelAndView(formData) }

    // This follows very similar logic to RegisterLandlordController, and must be kept in sync with it.
    @GetMapping("/$CONFIRMATION_PATH_SEGMENT")
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    fun getConfirmation(model: Model): String {
        val landlordId =
            confirmationService.getLastLandlordRegisteredThisSession()
                ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No assisted landlord was found in the session")

        val landlord =
            landlordService.retrieveLandlordById(landlordId)
                ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No landlord with id $landlordId was found in the database")

        model.addAttribute(
            "registrationNumber",
            RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
        )
        model.addAttribute("dashboardUrl", SYSTEM_OPERATOR_DASHBOARD_URL)

        // TODO PDJB-2149: Remove the ACTIVE_INACTIVE feature flag check and always add the scheduled deactivation date
        if (featureFlagManager.checkFeature(ACTIVE_INACTIVE)) {
            val scheduledDeactivationDate =
                LandlordScheduledDeactivationDateHelper.getScheduledDeactivationDateFromCreatedDate(landlord.createdDate)
            model.addAttribute("scheduledDeactivationDate", scheduledDeactivationDate.toJavaLocalDate())
        }

        val surveyUrl = INDIVIDUAL_LANDLORD_REGISTRATION_SURVEY_URL
        model.addAttribute("landlordRegistrationSurveyUrl", surveyUrl)

        model.addAttribute("isOrganisation", false)
        model.addAttribute("showOrgAdminContent", false)

        return "registerAsALandlordConfirmation"
    }

    private fun dispatch(
        stepPath: String,
        principal: Principal,
        action: StepLifecycleOrchestrator.() -> ModelAndView,
    ): ModelAndView =
        JourneyStepDispatcher.handleInitialisableRequest(
            stepPath,
            { journeyFactory.createJourneySteps() },
            { journeyFactory.initializeJourneyState(principal) },
            action,
        )

    companion object {
        const val ASSISTED_LANDLORD_REGISTRATION_ROUTE = "/$SYSTEM_OPERATOR_PATH_SEGMENT/$REGISTER_ASSISTED_LANDLORD_PATH_SEGMENT"
        const val ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE = "$ASSISTED_LANDLORD_REGISTRATION_ROUTE/$CONFIRMATION_PATH_SEGMENT"
    }
}
