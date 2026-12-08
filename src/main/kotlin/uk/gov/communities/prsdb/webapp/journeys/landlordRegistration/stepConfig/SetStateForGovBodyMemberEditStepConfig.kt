package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator.RedirectingStepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.OrgGovBodyMembersState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.clearGovBodyMemberFormData
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NoInputFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService

@JourneyFrameworkComponent
class SetStateForGovBodyMemberEditStepConfig(
    private val collectionKeyParameterService: CollectionKeyParameterService,
) : AbstractRequestableStepConfig<Complete, NoInputFormModel, OrgGovBodyMembersState>() {
    override val formModelClass = NoInputFormModel::class

    override fun getStepLifecycleOrchestrator(journeyStep: JourneyStep<*, *, *>) = RedirectingStepLifecycleOrchestrator(journeyStep)

    override fun getStepSpecificContent(state: OrgGovBodyMembersState): Map<String, Any?> = emptyMap()

    override fun chooseTemplate(state: OrgGovBodyMembersState): String = ""

    override fun beforeAttemptingToReachStep(state: OrgGovBodyMembersState): Boolean {
        val keyToEdit = collectionKeyParameterService.getParameterOrNull()
        val currentMap = state.governingBodyMembersMap ?: emptyMap()
        return keyToEdit != null && keyToEdit in currentMap.keys
    }

    override fun afterStepIsReached(state: OrgGovBodyMembersState) {
        val keyToEdit = collectionKeyParameterService.getParameterOrNull() ?: return
        // Always discard answers left over from an abandoned add or edit. Clearing on the list page isn't enough,
        // because the browser back button can show a cached list page and its change links without reloading it.
        state.clearGovBodyMemberFormData()
        state.editingGovBodyMemberId = keyToEdit
    }

    override fun mode(state: OrgGovBodyMembersState): Complete = Complete.COMPLETE
}

@JourneyFrameworkComponent
final class SetStateForGovBodyMemberEditStep(
    stepConfig: SetStateForGovBodyMemberEditStepConfig,
) : JourneyStep.RequestableStep<Complete, NoInputFormModel, OrgGovBodyMembersState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "load-governing-body-member-for-edit"
    }
}
