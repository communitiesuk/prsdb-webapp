package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import kotlinx.serialization.Serializable

@Serializable
data class SitePageSnapshot(
    val title: String,
    val links: List<CapturedLink>,
    val tabs: List<PageTab>,
)

@Serializable
data class PageTab(
    val id: String,
    val text: String,
)
