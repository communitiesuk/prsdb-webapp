package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.AbstractInternalStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService

enum class PaymentChannel {
    ONLINE,
    MOTO,
}

// Creates the payment in resolveNextDestination, so this step must never be a link target: building a URL to an
// internal step resolves its next destination
@JourneyFrameworkComponent
class StartPaymentStepConfig(
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) : AbstractInternalStepConfig<PaymentChannel, PaymentState>() {
    override fun mode(state: PaymentState) = getPaymentChannel()

    override fun resolveNextDestination(
        state: PaymentState,
        defaultDestination: Destination,
    ): Destination {
        val quote = checkNotNull(state.paymentQuote) { "No payment quote for journey ${state.journeyId}" }
        val paymentHandler = state.dependencies.paymentHandler
        val creationResult =
            when (getPaymentChannel()) {
                PaymentChannel.ONLINE -> paymentHandler.createPayment(quote)
                PaymentChannel.MOTO -> paymentHandler.createMotoPayment(quote)
            }

        return when (creationResult) {
            is PaymentCreationResult.NewPayment -> Destination.ExternalUrl(creationResult.nextUrl)
            PaymentCreationResult.ConcurrentPaymentStarted -> Destination(state.paymentSummaryStep)
        }
    }

    private fun getPaymentChannel() =
        if (actingAsLandlordSessionService.getActingSystemOperatorId() != null) PaymentChannel.MOTO else PaymentChannel.ONLINE
}

@JourneyFrameworkComponent
final class StartPaymentStep(
    stepConfig: StartPaymentStepConfig,
) : JourneyStep.InternalStep<PaymentChannel, PaymentState>(stepConfig)
