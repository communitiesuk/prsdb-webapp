package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod

@PrsdbWebService
class PaymentMetricsService(
    private val paymentRepository: PaymentRepository,
) {
    fun getMetrics(period: ReportingPeriod): PaymentMetricsDataModel {
        val numberOfSuccessfulPayments =
            paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, period.start, period.end)
        val totalSuccessfulPaymentAmountInPence =
            paymentRepository.sumAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, period.start, period.end)
        return PaymentMetricsDataModel(
            numberOfSuccessfulPayments = numberOfSuccessfulPayments,
            numberOfFailedPayments =
                paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.FAILED, period.start, period.end),
            totalSuccessfulPaymentAmountInPence = totalSuccessfulPaymentAmountInPence,
            // Worked out from the total and count shown on the page, rather than queried separately, so it always matches them
            averageSuccessfulPaymentAmountInPence =
                if (numberOfSuccessfulPayments == 0L) null else totalSuccessfulPaymentAmountInPence.toDouble() / numberOfSuccessfulPayments,
        )
    }
}
