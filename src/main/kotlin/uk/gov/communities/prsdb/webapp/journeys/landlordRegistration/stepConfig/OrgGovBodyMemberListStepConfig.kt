package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.OrgGovBodyMembersState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.clearGovBodyMemberFormData
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NoInputFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowActionsInputWithDestination
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService

@JourneyFrameworkComponent
class OrgGovBodyMemberListStepConfig(
    private val urlParameterService: CollectionKeyParameterService,
) : AbstractRequestableStepConfig<Complete, NoInputFormModel, OrgGovBodyMembersState>() {
    override val formModelClass = NoInputFormModel::class

    override fun getStepSpecificContent(state: OrgGovBodyMembersState) =
        mapOf(
            "addAnotherTitle" to "forms.orgGovBodyMemberList.heading",
            "optionalAddAnotherTitleParam" to (state.governingBodyMembersMap?.size ?: 0),
            "summaryText" to null,
            "showWarning" to false,
            "submitButtonText" to "forms.buttons.continue",
            "addAnotherButtonText" to "forms.orgGovBodyMemberList.buttons.addAnother",
            "summaryListData" to getMemberRows(state),
            // TODO PDJB-2412: Link to an internal step that clears abandoned answers, in case this page is shown from the browser cache
            "addAnotherUrl" to Destination(state.orgGovBodyWhoToProvideStep).toUrlStringOrNull(),
        )

    override fun afterStepIsReached(state: OrgGovBodyMembersState) {
        // ensure that if you ever get to this page we reset any state that is used by one of the buttons.
        // this means we can be certain all the buttons will always work even if you use the browser back buttons.
        state.editingGovBodyMemberId = null
        state.clearGovBodyMemberFormData()
    }

    private fun getMemberRows(state: OrgGovBodyMembersState): List<SummaryListRowViewModel> {
        val membersMap = state.governingBodyMembersMap ?: emptyMap()
        val showRemove = membersMap.size > 1 || state.allowRemovingLastMember
        return membersMap
            .toList()
            .sortedBy { it.first }
            .mapIndexed { displayIndex, (internalIndex, member) ->
                val actions =
                    buildList {
                        add(
                            SummaryListRowActionsInputWithDestination(
                                text = "forms.links.change",
                                destination =
                                    Destination(state.setStateForGovBodyMemberEditStep)
                                        .withUrlParameter(urlParameterService.createParameterPair(internalIndex)),
                            ),
                        )
                        if (showRemove) {
                            add(
                                SummaryListRowActionsInputWithDestination(
                                    text = "forms.links.remove",
                                    destination =
                                        Destination(state.removeGovBodyMemberStep)
                                            .withUrlParameter(urlParameterService.createParameterPair(internalIndex)),
                                ),
                            )
                        }
                    }
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    fieldHeading = "forms.orgGovBodyMemberList.memberName",
                    fieldValue = member.name,
                    actions = actions,
                    optionalFieldHeadingParam = displayIndex + 1,
                )
            }
    }

    override fun chooseTemplate(state: OrgGovBodyMembersState): String = "forms/addAnotherForm"

    override fun mode(state: OrgGovBodyMembersState) = getFormModelFromStateOrNull(state)?.let { Complete.COMPLETE }
}

@JourneyFrameworkComponent
final class OrgGovBodyMemberListStep(
    stepConfig: OrgGovBodyMemberListStepConfig,
) : RequestableStep<Complete, NoInputFormModel, OrgGovBodyMembersState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "organisation-governing-body-member-list"
    }
}
