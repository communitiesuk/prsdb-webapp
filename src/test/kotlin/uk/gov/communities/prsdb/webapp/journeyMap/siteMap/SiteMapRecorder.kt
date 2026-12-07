package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import kotlinx.serialization.Serializable
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestCondition
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestError
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestNode
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestVariant

@Serializable
data class CapturedLink(
    val href: String,
    val text: String,
    // In the header or footer, which every page shares, rather than the page's own content
    val shared: Boolean,
)

data class CapturedImages(
    val image: String?,
    val thumbnail: String?,
    val mobileImage: String?,
)

class SiteMapRecorder(
    private val maxVariants: Int,
    private val capture: (pageId: String, variantNumber: Int) -> CapturedImages,
) {
    private val variants = linkedMapOf<String, MutableList<Pair<String, ManifestVariant>>>()
    private val skipped = mutableMapOf<String, Int>()
    private val links = linkedMapOf<String, MutableSet<Pair<String, CapturedLink>>>()
    val errors = mutableListOf<ManifestError>()

    fun hasVariant(
        pageId: String,
        hash: String,
    ) = variants[pageId].orEmpty().any { it.first == hash }

    fun recordVariant(
        pageId: String,
        hash: String,
        conditions: List<ManifestCondition>,
    ) {
        val pageVariants = variants.getOrPut(pageId) { mutableListOf() }
        if (pageVariants.any { it.first == hash }) return
        if (pageVariants.size >= maxVariants) {
            skipped.merge(pageId, 1, Int::plus)
            return
        }
        val number = pageVariants.size + 1
        val images = capture(pageId, number)
        pageVariants += hash to
            ManifestVariant("v$number", images.image, images.thumbnail, images.mobileImage, conditions, ManifestNode.ORIGIN_MAIN)
    }

    fun recordLinks(
        pageId: String,
        url: String,
        pageLinks: List<CapturedLink>,
    ) {
        links.getOrPut(pageId) { linkedSetOf() } += pageLinks.map { url to it }
    }

    fun recordError(
        pageId: String,
        kind: String,
        detail: String,
    ) {
        errors += ManifestError(pageId, kind, detail)
    }

    fun variantsOf(pageId: String) = variants[pageId].orEmpty().map { it.second }

    fun skipped(pageId: String) = skipped[pageId] ?: 0

    // Each link with the url of the page it was found on
    fun linksOf(pageId: String) = links[pageId].orEmpty().toList()
}
