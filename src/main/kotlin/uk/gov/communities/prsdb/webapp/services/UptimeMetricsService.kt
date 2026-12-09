package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.clients.SentryClient
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.Duration
import java.time.Instant

@PrsdbWebService
class UptimeMetricsService(
    private val sentryClient: SentryClient,
    private val clock: Clock = Clock.systemUTC(),
) {
    fun getUptimePercentageForLast30Days(): BigDecimal? =
        try {
            val end = Instant.now(clock)
            val counts = sentryClient.getUptimeCheckCounts(end.minus(UPTIME_WINDOW), end)
            // Matches Sentry's own uptime figure: missed windows and failures outside an incident aren't downtime
            val countedChecks = counts.success + counts.failureIncident
            if (countedChecks == 0L) {
                null
            } else {
                // Rounded down so any downtime never shows as 100%
                BigDecimal
                    .valueOf(counts.success)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(countedChecks), 3, RoundingMode.DOWN)
            }
        } catch (e: Exception) {
            println("Failed to fetch uptime check counts from Sentry: ${e.message}")
            null
        }

    companion object {
        private val UPTIME_WINDOW = Duration.ofDays(30)
    }
}
