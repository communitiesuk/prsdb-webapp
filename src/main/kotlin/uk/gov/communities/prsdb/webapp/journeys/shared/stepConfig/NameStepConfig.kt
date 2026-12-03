package uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyState
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NameFormModel

@JourneyFrameworkComponent
class NameStepConfig : AbstractRequestableStepConfig<Complete, NameFormModel, JourneyState>() {
    override val formModelClass = NameFormModel::class

    override fun getStepSpecificContent(state: JourneyState) =
        mapOf(
            "fieldSetHeading" to "forms.name.fieldSetHeading",
            "fieldSetHint" to "forms.name.fieldSetHint",
            "label" to "forms.name.label",
            "useNameAutocomplete" to true,
            "submitButtonText" to "forms.buttons.continue",
        )

    override fun chooseTemplate(state: JourneyState) = "forms/nameForm"

    override fun mode(state: JourneyState) = getFormModelFromStateOrNull(state)?.let { Complete.COMPLETE }
}

@JourneyFrameworkComponent
final class NameStep(
    stepConfig: NameStepConfig,
) : RequestableStep<Complete, NameFormModel, JourneyState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "name"
    }
}
