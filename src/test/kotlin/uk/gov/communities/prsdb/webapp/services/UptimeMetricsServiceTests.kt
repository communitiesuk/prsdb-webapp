package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.clients.SentryClient
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeCheckCounts
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UptimeMetricsServiceTests {
    private lateinit var sentryClient: SentryClient
    private lateinit var uptimeMetricsService: UptimeMetricsService

    private val period = ReportingPeriod(Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-11-30T23:59:59Z"))

    @BeforeEach
    fun setUp() {
        sentryClient = mock()
        uptimeMetricsService = UptimeMetricsService(sentryClient)
    }

    @Test
    fun `getUptimePercentage requests the reporting period`() {
        whenever(sentryClient.getUptimeCheckCounts(any(), any())).thenReturn(SentryUptimeCheckCounts(success = 1))

        uptimeMetricsService.getUptimePercentage(period)

        verify(sentryClient).getUptimeCheckCounts(period.start, period.end)
    }

    @Test
    fun `getUptimePercentage counts successes against incident failures only`() {
        whenever(sentryClient.getUptimeCheckCounts(any(), any())).thenReturn(
            SentryUptimeCheckCounts(success = 750, failure = 100, failureIncident = 250, missedWindow = 100),
        )

        assertEquals(BigDecimal("75.000"), uptimeMetricsService.getUptimePercentage(period))
    }

    @Test
    fun `getUptimePercentage rounds down to 3 decimal places`() {
        // 999,999 / 1,000,000 = 99.9999%, which must not round up to 100.000%
        whenever(sentryClient.getUptimeCheckCounts(any(), any())).thenReturn(
            SentryUptimeCheckCounts(success = 999_999, failureIncident = 1),
        )

        assertEquals(BigDecimal("99.999"), uptimeMetricsService.getUptimePercentage(period))
    }

    @Test
    fun `getUptimePercentage returns null when there are no counted checks`() {
        whenever(sentryClient.getUptimeCheckCounts(any(), any())).thenReturn(
            SentryUptimeCheckCounts(failure = 3, missedWindow = 2),
        )

        assertNull(uptimeMetricsService.getUptimePercentage(period))
    }

    @Test
    fun `getUptimePercentage returns null when the Sentry call fails`() {
        whenever(sentryClient.getUptimeCheckCounts(any(), any())).thenThrow(RuntimeException("Sentry unavailable"))

        assertNull(uptimeMetricsService.getUptimePercentage(period))
    }
}
