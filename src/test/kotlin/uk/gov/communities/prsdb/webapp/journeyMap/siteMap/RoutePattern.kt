package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import java.net.URI

// A route such as /landlord/property-details/{propertyOwnershipId}, where each placeholder matches one path segment
class RoutePattern private constructor(
    private val regex: Regex,
) {
    constructor(route: String) : this(Regex("^" + segments(route) { if (it.isPlaceholder()) ANY_SEGMENT else Regex.escape(it) } + "$"))

    fun matches(pathOrUrl: String) = regex.matches(pathOf(pathOrUrl))

    companion object {
        private const val ANY_SEGMENT = "[^/]+"

        // Journey descriptors hold base paths with concrete ids, which stand for the same journey with any id
        fun journey(basePath: String) =
            RoutePattern(Regex("^" + segments(basePath) { if (it.isId()) ANY_SEGMENT else Regex.escape(it) } + "(/.*)?$"))

        fun pathOf(pathOrUrl: String): String =
            URI(pathOrUrl.substringBefore('#').replace(" ", "%20"))
                .rawPath
                .orEmpty()
                .trimEnd('/')
                .ifEmpty { "/" }

        private fun segments(
            route: String,
            transform: (String) -> String,
        ) = route
            .substringBefore('?')
            .substringBefore('#')
            .trimEnd('/')
            .split("/")
            .joinToString("/") { if (it.isEmpty()) it else transform(it) }

        private fun String.isPlaceholder() = startsWith("{") && endsWith("}")

        private fun String.isId() = isNotEmpty() && all(Char::isDigit)
    }
}
