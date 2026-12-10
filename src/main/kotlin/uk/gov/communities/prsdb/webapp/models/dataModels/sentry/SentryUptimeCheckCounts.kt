package uk.gov.communities.prsdb.webapp.models.dataModels.sentry

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class SentryUptimeCheckCounts(
    val success: Long = 0,
    val failure: Long = 0,
    @param:JsonProperty("failure_incident") @get:JsonProperty("failure_incident") val failureIncident: Long = 0,
    @param:JsonProperty("missed_window") @get:JsonProperty("missed_window") val missedWindow: Long = 0,
) {
    operator fun plus(other: SentryUptimeCheckCounts) =
        SentryUptimeCheckCounts(
            success = success + other.success,
            failure = failure + other.failure,
            failureIncident = failureIncident + other.failureIncident,
            missedWindow = missedWindow + other.missedWindow,
        )
}
