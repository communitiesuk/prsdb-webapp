package uk.gov.communities.prsdb.webapp.models.dataModels.sentry

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonPropertyOrder

@JsonFormat(shape = JsonFormat.Shape.ARRAY)
@JsonPropertyOrder("bucketStartEpochSecond", "counts")
data class SentryUptimeStatsBucket(
    val bucketStartEpochSecond: Long,
    val counts: SentryUptimeCheckCounts,
)
