package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.clients.GovUkPayClient
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.exceptions.GovUkPayException
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayAccount
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCardBrand
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayPaymentStatus
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

@ExtendWith(MockitoExtension::class)
class PaymentMetricsServiceTests {
    @Mock
    private lateinit var paymentRepository: PaymentRepository

    @Mock
    private lateinit var govUkPayClient: GovUkPayClient

    @InjectMocks
    private lateinit var paymentMetricsService: PaymentMetricsService

    private val start = Instant.parse("2025-01-01T00:00:00Z")
    private val end = Instant.parse("2025-01-31T23:59:59Z")
    private val period = ReportingPeriod(start, end)

    // The period end plus one second, as GOV.UK Pay's to_date is exclusive
    private val expectedToDate = Instant.parse("2025-02-01T00:00:00Z")

    @Test
    fun `getMetrics works out the average succeeded amount as the total divided by the count`() {
        // Arrange
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end)).thenReturn(3L)
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.FAILED, start, end)).thenReturn(2L)
        whenever(paymentRepository.sumAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end))
            .thenReturn(16250L)

        // Act
        val metrics = paymentMetricsService.getMetrics(period)

        // Assert
        assertEquals(16250.0 / 3, metrics.averageSuccessfulPaymentAmountInPence)
    }

    @Test
    fun `getMetrics returns a null average when there are no succeeded payments in the period`() {
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end)).thenReturn(0L)
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.FAILED, start, end)).thenReturn(0L)
        whenever(paymentRepository.sumAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end))
            .thenReturn(0L)

        val metrics = paymentMetricsService.getMetrics(period)

        assertNull(metrics.averageSuccessfulPaymentAmountInPence)
    }

    @Test
    fun `getSuccessfulPaymentCountsByCardBrand sums the online and MOTO successful payment counts for every card brand`() {
        // Arrange
        whenever(govUkPayClient.countPayments(any(), any(), any(), any(), any())).thenReturn(0)
        whenever(
            govUkPayClient.countPayments(
                GovUkPayPaymentStatus.SUCCESS,
                GovUkPayCardBrand.VISA,
                start,
                expectedToDate,
                GovUkPayAccount.ONLINE,
            ),
        ).thenReturn(5)
        whenever(
            govUkPayClient.countPayments(
                GovUkPayPaymentStatus.SUCCESS,
                GovUkPayCardBrand.VISA,
                start,
                expectedToDate,
                GovUkPayAccount.MOTO,
            ),
        ).thenReturn(2)
        whenever(
            govUkPayClient.countPayments(
                GovUkPayPaymentStatus.SUCCESS,
                GovUkPayCardBrand.MASTER_CARD,
                start,
                expectedToDate,
                GovUkPayAccount.ONLINE,
            ),
        ).thenReturn(1)

        // Act
        val counts = paymentMetricsService.getSuccessfulPaymentCountsByCardBrand(period)

        // Assert
        assertEquals(GovUkPayCardBrand.entries.toSet(), counts?.keys)
        assertEquals(7L, counts?.get(GovUkPayCardBrand.VISA))
        assertEquals(1L, counts?.get(GovUkPayCardBrand.MASTER_CARD))
        assertEquals(0L, counts?.get(GovUkPayCardBrand.MAESTRO))
    }

    @Test
    fun `getSuccessfulPaymentCountsByCardBrand returns null when a GOV UK Pay search fails`() {
        whenever(govUkPayClient.countPayments(any(), any(), any(), any(), any())).thenThrow(GovUkPayException("unavailable"))

        assertNull(paymentMetricsService.getSuccessfulPaymentCountsByCardBrand(period))
    }
}
