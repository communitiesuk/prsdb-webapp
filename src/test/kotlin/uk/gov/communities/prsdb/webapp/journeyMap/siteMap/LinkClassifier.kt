package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import java.net.URI

data class SitePage(
    val id: String,
    val title: String,
    val route: String,
    val expectedStatus: Int = 200,
    // Error pages are reached by a status, not a link, and their routes can lie inside journeys
    val linkable: Boolean = true,
)

data class JourneyRef(
    val name: String,
    val title: String,
    val basePath: String,
)

sealed interface LinkTarget {
    data class Page(
        val id: String,
    ) : LinkTarget

    data class Journey(
        val name: String,
    ) : LinkTarget

    data class Unlisted(
        val path: String,
    ) : LinkTarget

    data object Ignored : LinkTarget
}

class LinkClassifier(
    origin: String,
    pages: List<SitePage>,
    journeys: List<JourneyRef>,
    private val ignoredPrefixes: List<String>,
) {
    private val host = URI(origin).authority
    private val pagePatterns = pages.filter { it.linkable }.map { it.id to RoutePattern(it.route) }
    private val journeyPatterns = journeys.map { it.name to RoutePattern.journey(it.basePath) }

    fun classify(
        href: String,
        currentUrl: String,
    ): LinkTarget {
        val uri = runCatching { URI(href.replace(" ", "%20")) }.getOrNull() ?: return LinkTarget.Ignored
        if (uri.scheme !in setOf("http", "https") || uri.authority != host) return LinkTarget.Ignored
        val path = RoutePattern.pathOf(href)
        if (path == RoutePattern.pathOf(currentUrl)) return LinkTarget.Ignored
        pagePatterns.firstOrNull { (_, pattern) -> pattern.matches(path) }?.let { return LinkTarget.Page(it.first) }
        journeyPatterns.firstOrNull { (_, pattern) -> pattern.matches(path) }?.let { return LinkTarget.Journey(it.first) }
        if (ignoredPrefixes.any { path == it || path.startsWith("$it/") }) return LinkTarget.Ignored
        return LinkTarget.Unlisted(path)
    }
}
