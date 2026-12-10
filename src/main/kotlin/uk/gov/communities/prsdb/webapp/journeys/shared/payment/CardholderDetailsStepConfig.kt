package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.CardholderDetailsFormModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService

@JourneyFrameworkComponent
class CardholderDetailsStepConfig(
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) : AbstractStartPaymentStepConfig<CardholderDetailsFormModel>() {
    override val formModelClass = CardholderDetailsFormModel::class

    override fun getStepSpecificContent(state: PaymentState) = mapOf<String, Any?>()

    override fun chooseTemplate(state: PaymentState) = "forms/cardholderDetailsForm"

    override fun beforeAttemptingToReachStep(state: PaymentState): Boolean =
        actingAsLandlordSessionService.getActingSystemOperatorId() != null

    override fun afterStepDataIsAdded(state: PaymentState) {
        try {
            super.afterStepDataIsAdded(state)
        } catch (exception: Exception) {
            state.clearStepData(stepDataKey)
            throw exception
        }
    }

    override fun resolveNextDestination(
        state: PaymentState,
        defaultDestination: Destination,
    ): Destination {
        // Cleared before anything can fail, and this step isn't savable(), so the name is never saved to the database
        val formModel = getFormModelFromState(state)
        state.clearStepData(stepDataKey)
        val cardholderName = formModel.toCardholderName()

        return resolvePaymentDestination(state, state.paymentSummaryStep.formModelOrNull?.getQuoteDateOrNull()) { quote ->
            state.dependencies.paymentHandler.createMotoPayment(quote, cardholderName).toDestination(state)
        }
    }
}

@JourneyFrameworkComponent
final class CardholderDetailsStep(
    stepConfig: CardholderDetailsStepConfig,
) : RequestableStep<Complete, CardholderDetailsFormModel, PaymentState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "cardholder-details"
    }
}
