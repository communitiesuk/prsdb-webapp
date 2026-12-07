package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

@ExtendWith(MockitoExtension::class)
class PaymentMetricsServiceTests {
    @Mock
    private lateinit var paymentRepository: PaymentRepository

    @InjectMocks
    private lateinit var paymentMetricsService: PaymentMetricsService

    private val start = Instant.parse("2025-01-01T00:00:00Z")
    private val end = Instant.parse("2025-01-31T23:59:59Z")
    private val period = ReportingPeriod(start, end)

    @Test
    fun `getMetrics returns the succeeded and failed payment counts and the total and average succeeded amounts over the period`() {
        // Arrange
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end)).thenReturn(3L)
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.FAILED, start, end)).thenReturn(2L)
        whenever(paymentRepository.sumAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end))
            .thenReturn(16250L)
        whenever(paymentRepository.findAverageAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end))
            .thenReturn(5416.67)

        // Act
        val metrics = paymentMetricsService.getMetrics(period)

        // Assert
        assertEquals(3L, metrics.numberOfSuccessfulPayments)
        assertEquals(2L, metrics.numberOfFailedPayments)
        assertEquals(16250L, metrics.totalSuccessfulPaymentAmountInPence)
        assertEquals(5416.67, metrics.averageSuccessfulPaymentAmountInPence)
    }

    @Test
    fun `getMetrics returns a null average when there are no succeeded payments in the period`() {
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end)).thenReturn(0L)
        whenever(paymentRepository.countByStatusAndPaymentCreatedAtBetween(PaymentStatus.FAILED, start, end)).thenReturn(0L)
        whenever(paymentRepository.findAverageAmountInPenceByStatusAndPaymentCreatedAtBetween(PaymentStatus.SUCCEEDED, start, end))
            .thenReturn(null)

        val metrics = paymentMetricsService.getMetrics(period)

        assertNull(metrics.averageSuccessfulPaymentAmountInPence)
    }
}
