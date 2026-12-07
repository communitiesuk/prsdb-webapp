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

    // Only MOTO payments, which a system operator takes on a landlord's behalf, need the cardholder's name
    override fun beforeAttemptingToReachStep(state: PaymentState): Boolean =
        actingAsLandlordSessionService.getActingSystemOperatorId() != null

    // The name is normally cleared in resolveNextDestination, which won't run if these checks fail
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
        // The name is only needed to create the payment, so it's cleared from the journey state before anything else can
        // fail. Spring Session saves the session at the end of a request even if it fails, and a later savable() step
        // would save the whole journey state to the database. Keeping the name out of the database relies on:
        // - this step not being savable(), as savable steps save the journey state before resolveNextDestination runs
        // - afterStepDataIsAdded clearing the name if it fails, as resolveNextDestination doesn't run then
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
