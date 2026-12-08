package uk.gov.communities.prsdb.webapp.services

import org.slf4j.LoggerFactory
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.clients.GovUkPayClient
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayAccount
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCardBrand
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayPaymentStatus
import java.time.temporal.ChronoUnit

@PrsdbWebService
class PaymentMetricsService(
    private val paymentRepository: PaymentRepository,
    private val govUkPayClient: GovUkPayClient,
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

    fun getSuccessfulPaymentCountsByCardBrand(period: ReportingPeriod): Map<GovUkPayCardBrand, Long>? {
        // GOV.UK Pay's to_date is exclusive and only accurate to the second, but the reporting period's end is inclusive
        val toDate = period.end.truncatedTo(ChronoUnit.SECONDS).plusSeconds(1)
        return try {
            GovUkPayCardBrand.entries.associateWith { cardBrand ->
                GovUkPayAccount.entries.sumOf { account ->
                    govUkPayClient
                        .countPayments(GovUkPayPaymentStatus.SUCCESS, cardBrand, period.start, toDate, account)
                        .toLong()
                }
            }
        } catch (exception: Exception) {
            // Show no breakdown rather than a misleading partial one if any search fails
            logger.warn("Failed to fetch payment counts by card brand from GOV.UK Pay", exception)
            null
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(PaymentMetricsService::class.java)
    }
}
