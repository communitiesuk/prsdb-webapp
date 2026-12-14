package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.update.epc

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.EpcRegistrationCyaSummaryRowsFactory
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NoInputFormModel
import uk.gov.communities.prsdb.webapp.services.EpcCertificateUrlProvider

@JourneyFrameworkComponent
class UpdateCheckEpcAnswersStepConfig(
    private val epcCertificateUrlProvider: EpcCertificateUrlProvider,
    private val featureFlagManager: FeatureFlagManager,
) : AbstractRequestableStepConfig<Complete, NoInputFormModel, UpdateEpcJourneyState>() {
    override val formModelClass = NoInputFormModel::class

    override fun getStepSpecificContent(state: UpdateEpcJourneyState): Map<String, Any?> {
        val factory =
            EpcRegistrationCyaSummaryRowsFactory(
                epcCertificateUrlProvider,
                state.epcDetailsTask,
                // TODO PDJB-2006: Remove this argument when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
                featureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE),
            ) { step ->
                Destination.VisitableStep(step, state.getCyaJourneyId(step))
            }
        return mapOf(
            "epcCardTitle" to factory.createEpcCardTitle(),
            "epcCardActions" to factory.createEpcCardActions(),
            "epcCardRows" to factory.createEpcCardRows(),
            "epcExpiredTextKey" to factory.getEpcExpiredTextKey(),
            "tenancyCheckRows" to factory.createTenancyCheckRows(),
            "lowRatingTextKey" to factory.getLowRatingTextKey(),
            "exemptionReasonRows" to factory.createExemptionReasonRows(),
            "nonEpcRows" to factory.createNonEpcRows(),
            "insetTextKey" to factory.getInsetTextKey(),
            "submitButtonText" to "forms.buttons.confirmAndSubmitUpdate",
            "submitButton" to "transactionSubmitButton",
        )
    }

    override fun chooseTemplate(state: UpdateEpcJourneyState) = "forms/checkEpcAnswersForm"

    override fun mode(state: UpdateEpcJourneyState) = getFormModelFromStateOrNull(state)?.let { Complete.COMPLETE }
}

@JourneyFrameworkComponent
final class UpdateCheckEpcAnswersStep(
    stepConfig: UpdateCheckEpcAnswersStepConfig,
) : RequestableStep<Complete, NoInputFormModel, UpdateEpcJourneyState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "check-epc-answers"
    }
}
