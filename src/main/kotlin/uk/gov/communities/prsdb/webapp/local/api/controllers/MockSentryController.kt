package uk.gov.communities.prsdb.webapp.local.api.controllers

import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbRestController
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeCheckCounts
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeStatsBucket

@Profile("local")
@PrsdbRestController
@RequestMapping("/local/sentry")
class MockSentryController {
    // Sentry's path has a trailing slash, which the trailing slash filter trims before it reaches this mapping
    @GetMapping("/api/0/organizations/{organisationSlug}/uptime-stats")
    fun uptimeStats(
        @PathVariable organisationSlug: String,
        @RequestParam uptimeDetectorId: String,
        @RequestParam since: Long,
        @RequestParam until: Long,
    ): Map<String, List<SentryUptimeStatsBucket>> = mapOf(uptimeDetectorId to listOf(SentryUptimeStatsBucket(since, MOCK_CHECK_COUNTS)))

    companion object {
        // Roughly 30 days of one-minute checks with about 30 minutes of downtime (≈ 99.93% uptime)
        private val MOCK_CHECK_COUNTS =
            SentryUptimeCheckCounts(success = 43_165, failure = 3, failureIncident = 30, missedWindow = 2)
    }
}
