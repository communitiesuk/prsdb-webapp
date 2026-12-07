package uk.gov.communities.prsdb.webapp.controllers

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.ModelAndView
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.CertificateUploadHelper
import uk.gov.communities.prsdb.webapp.journeys.FormData
import uk.gov.communities.prsdb.webapp.journeys.JourneyStepDispatcher
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.services.LettingAgentAccessService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import java.time.Instant
import java.util.UUID

abstract class AbstractLettingAgentUpdateController(
    private val lettingAgentAccessService: LettingAgentAccessService,
    private val propertyOwnershipService: PropertyOwnershipService,
) {
    @GetMapping("/{*stepPath}")
    fun getUpdateStep(
        @PathVariable token: UUID,
        @PathVariable stepPath: String,
    ): ModelAndView = dispatchJourneyStep(stepPath, token) { getStepModelAndView() }

    @PostMapping("/{*stepPath}")
    fun postUpdateStep(
        @PathVariable token: UUID,
        @PathVariable stepPath: String,
        @RequestParam formData: FormData,
    ): ModelAndView {
        val annotatedFormData = CertificateUploadHelper.annotateFormDataForMetadataOnlyFileUpload(formData)

        return dispatchJourneyStep(stepPath, token) { postStepModelAndView(annotatedFormData) }
    }

    protected abstract fun createJourneySteps(
        propertyOwnershipId: Long,
        returnUrl: String,
    ): Map<String, StepLifecycleOrchestrator>

    protected abstract fun initialiseJourneyState(
        token: UUID,
        currentLastModifiedDate: Instant,
    ): String

    protected open fun resolveLastModifiedDate(propertyOwnership: PropertyOwnership): Instant = propertyOwnership.getMostRecentlyUpdated()

    protected fun dispatchJourneyStep(
        stepPath: String,
        token: UUID,
        dispatch: StepLifecycleOrchestrator.() -> ModelAndView,
    ): ModelAndView {
        val propertyOwnership =
            lettingAgentAccessService.getInvitationByTokenOrNull(token)?.propertyOwnership
                ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No letting agent access found for token $token")

        propertyOwnershipService.throwIfCurrentUserNotAuthorizedToEdit(propertyOwnership.id)

        val returnUrl = LettingAgentPropertyDetailsController.getLettingAgentPropertyDetailsPath(token)

        return JourneyStepDispatcher.handleInitialisableRequest(
            rawStepPath = stepPath,
            createRoutingMap = { createJourneySteps(propertyOwnership.id, returnUrl) },
            initialiseJourney = { initialiseJourneyState(token, resolveLastModifiedDate(propertyOwnership)) },
            dispatch = dispatch,
        )
    }
}
