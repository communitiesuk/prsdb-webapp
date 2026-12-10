package uk.gov.communities.prsdb.webapp.clients

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeCheckCounts
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeStatsBucket
import java.time.Instant

/**
 * API reference: https://docs.sentry.io/api/crons/retrieve-check-stats-for-an-organizations-uptime-monitors/
 *
 * Locally, requests are served by [uk.gov.communities.prsdb.webapp.local.api.controllers.MockSentryController].
 */
@PrsdbWebService
class SentryClient(
    @Qualifier("sentry-client") private val client: RestClient,
    @Value("\${sentry.organisation-slug}") private val organisationSlug: String,
    @Value("\${sentry.uptime-monitor-id}") private val uptimeMonitorId: String,
) {
    fun getUptimeCheckCounts(
        start: Instant,
        end: Instant,
    ): SentryUptimeCheckCounts {
        val bucketsByMonitorId =
            client
                .get()
                .uri { uriBuilder ->
                    uriBuilder
                        .path("/api/0/organizations/{organisationSlug}/uptime-stats/")
                        .queryParam("uptimeDetectorId", uptimeMonitorId)
                        .queryParam("since", start.epochSecond)
                        .queryParam("until", end.epochSecond)
                        .build(organisationSlug)
                }.retrieve()
                .body<Map<String, List<SentryUptimeStatsBucket>>>()

        // Sentry leaves out a monitor that had no checks in the range
        return bucketsByMonitorId
            ?.get(uptimeMonitorId)
            .orEmpty()
            .fold(SentryUptimeCheckCounts()) { total, bucket -> total + bucket.counts }
    }
}
