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
    fun getMetrics(period: ReportingPeriod): PaymentMetricsDataModel =
        PaymentMetricsDataModel(
            numberOfSuccessfulPayments =
                paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, period.start, period.end),
            numberOfFailedPayments =
                paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.FAILED, period.start, period.end),
            totalSuccessfulPaymentAmountInPence =
                paymentRepository.sumAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, period.start, period.end),
            averageSuccessfulPaymentAmountInPence =
                paymentRepository.findAverageAmountInPenceByStatusAndPaymentCreatedAtBetween(
                    PaymentStatus.SUCCEEDED,
                    period.start,
                    period.end,
                ),
        )
}
