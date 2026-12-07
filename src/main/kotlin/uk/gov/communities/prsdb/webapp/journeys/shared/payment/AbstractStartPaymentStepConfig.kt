package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import uk.gov.communities.prsdb.webapp.exceptions.CyaDataHasChangedException
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.FormModel
import java.time.LocalDate

// Shared by the steps that can start a payment, so continuing from any of them checks the payment can still go ahead
abstract class AbstractStartPaymentStepConfig<TFormModel : FormModel> :
    AbstractRequestableStepConfig<Complete, TFormModel, PaymentState>() {
    override val changesAnswers = false

    override fun mode(state: PaymentState) = getFormModelFromStateOrNull(state)?.let { Complete.COMPLETE }

    override fun resolveChosenTemplate(
        state: PaymentState,
        templateName: String,
    ): Destination = getNoPaymentDueDestinationOrNull(state, state.paymentQuote) ?: super.resolveChosenTemplate(state, templateName)

    override fun afterStepIsReached(state: PaymentState) {
        if (state.dependencies.answersChangedSinceConfirmation) {
            throw CyaDataHasChangedException("Answers changed after confirmation for journey ${state.journeyId}")
        }
    }

    override fun afterStepDataIsAdded(state: PaymentState) {
        state.paymentOutcome = null
        state.paymentReference = null

        if (state.dependencies.paymentHandler.isPropertyAlreadyRegistered()) {
            state.dependencies.isPropertyAlreadyRegistered = true
        }
    }

    protected fun resolvePaymentDestination(
        state: PaymentState,
        shownQuoteDate: LocalDate?,
        startPayment: (PropertyPaymentQuote) -> Destination,
    ): Destination {
        val dependencies = state.dependencies
        if (dependencies.isPropertyAlreadyRegistered == true) {
            return Destination(dependencies.alreadyRegisteredStep)
        }

        val today = LocalDate.now(DateTimeHelper.UK_ZONE)
        val quote = state.paymentQuote

        if (shownQuoteDate != today || quote == null || quote.quoteDate != shownQuoteDate) {
            state.paymentQuote = dependencies.paymentHandler.getQuote(today)
            // TODO PDJB-1869: Inform the user about the updated payment total when a stale quote redirects them back to the payment summary
            //  page. For now, we will just redirect them back to the payment summary page with the updated total and no info text.
            return Destination(state.paymentSummaryStep)
        }

        getNoPaymentDueDestinationOrNull(state, quote)?.let { return it }

        return startPayment(quote)
    }

    protected fun PaymentCreationResult.toDestination(state: PaymentState): Destination =
        when (this) {
            is PaymentCreationResult.NewPayment -> Destination.ExternalUrl(nextUrl)
            PaymentCreationResult.ConcurrentPaymentStarted -> Destination(state.paymentSummaryStep)
        }

    private fun getNoPaymentDueDestinationOrNull(
        state: PaymentState,
        quote: PropertyPaymentQuote?,
    ): Destination? = if (quote?.amountInPence == 0) state.dependencies.noPaymentDueDestination else null
}
