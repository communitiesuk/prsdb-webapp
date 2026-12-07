package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_FEE_GUIDANCE_URL
import uk.gov.communities.prsdb.webapp.helpers.PaymentHelper
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PaymentSummaryFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.services.PaymentService
import java.time.format.DateTimeFormatter
import java.util.Locale

@JourneyFrameworkComponent
class PaymentSummaryStepConfig(
    private val paymentService: PaymentService,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) : AbstractStartPaymentStepConfig<PaymentSummaryFormModel>() {
    override val formModelClass = PaymentSummaryFormModel::class

    override fun getStepSpecificContent(state: PaymentState): Map<String, Any?> {
        val dependencies = state.dependencies
        val quote = dependencies.paymentHandler.getQuote()
        state.paymentQuote = quote

        val firstChargeableDate = paymentService.getFirstChargeableDate(quote.chargeablePeriodStartDate)

        return mapOf(
            "annualFee" to PaymentHelper.formatPence(paymentService.getAnnualFeeInPence()),
            "firstChargeableDate" to firstChargeableDate.format(DATE_FORMATTER),
            "isPreGratisPeriod" to firstChargeableDate.isAfter(quote.chargeablePeriodStartDate),
            "summaryListRows" to getSummaryListRows(dependencies.paymentSummaryAddressLines, quote),
            "summaryInsetText" to dependencies.paymentContentKeys.summaryInsetText,
            "propertyFeeGuidanceUrl" to PROPERTY_FEE_GUIDANCE_URL,
            "quoteDate" to quote.quoteDate.toString(),
            // System operators enter the cardholder's name before going to payment
            "submitButtonText" to if (isSystemOperatorActingAsLandlord()) "forms.buttons.continue" else "payment.summary.button",
        )
    }

    private fun getSummaryListRows(
        addressLines: List<String>,
        quote: PropertyPaymentQuote,
    ) = listOf(
        SummaryListRowViewModel("payment.summary.summaryList.address", addressLines),
        SummaryListRowViewModel("payment.summary.summaryList.payment", PaymentHelper.formatPence(quote.amountInPence)),
        SummaryListRowViewModel("payment.summary.summaryList.paymentDate", quote.quoteDate.format(DATE_FORMATTER)),
        SummaryListRowViewModel("payment.summary.summaryList.renewalDate", quote.renewalDate.format(DATE_FORMATTER)),
    )

    override fun chooseTemplate(state: PaymentState) = "forms/paymentSummary"

    override fun resolveNextDestination(
        state: PaymentState,
        defaultDestination: Destination,
    ): Destination =
        resolvePaymentDestination(state, getFormModelFromState(state).getQuoteDateOrNull()) { quote ->
            if (isSystemOperatorActingAsLandlord()) {
                // MOTO payments are created once the cardholder's name has been entered
                Destination(state.cardholderDetailsStep)
            } else {
                state.dependencies.paymentHandler.createPayment(quote).toDestination(state)
            }
        }

    private fun isSystemOperatorActingAsLandlord() = actingAsLandlordSessionService.getActingSystemOperatorId() != null

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    }
}

@JourneyFrameworkComponent
final class PaymentSummaryStep(
    stepConfig: PaymentSummaryStepConfig,
) : RequestableStep<Complete, PaymentSummaryFormModel, PaymentState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "payment-summary"
    }
}
