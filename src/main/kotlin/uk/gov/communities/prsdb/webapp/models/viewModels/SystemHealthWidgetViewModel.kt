package uk.gov.communities.prsdb.webapp.models.viewModels

import java.time.Instant

data class SystemHealthWidgetViewModel(
    val id: String,
    val title: String,
    val fetchedAt: Instant?,
    val stale: Boolean,
)
