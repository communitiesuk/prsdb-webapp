package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyInfo
import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyMapManifest
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestEdge
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestEntry
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestGap
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestLink
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestNode

class SiteMapAssembler(
    private val classifier: LinkClassifier,
) {
    fun assemble(
        info: JourneyInfo,
        pages: List<SitePage>,
        journeys: List<JourneyRef>,
        recorder: SiteMapRecorder,
        entries: List<ManifestEntry>,
    ): JourneyMapManifest {
        val edges = mutableListOf<ManifestEdge>()
        val unlisted = linkedSetOf<ManifestLink>()
        val linkedJourneys = linkedSetOf<String>()
        pages.forEach { page ->
            recorder.linksOf(page.id).forEach { (url, link) ->
                val from = if (link.shared) SHARED_NODE_ID else page.id
                when (val target = classifier.classify(link.href, url)) {
                    is LinkTarget.Page -> if (target.id != from) edges += edge(from, target.id, link.text)
                    is LinkTarget.Journey -> {
                        linkedJourneys += target.name
                        edges += edge(from, journeyNodeId(target.name), link.text)
                    }
                    is LinkTarget.Unlisted -> if (!link.shared) unlisted += ManifestLink(page.id, target.path, link.text)
                    LinkTarget.Ignored -> Unit
                }
            }
        }
        val pageNodes =
            pages.map { page ->
                ManifestNode(
                    id = page.id,
                    kind = ManifestNode.PAGE,
                    route = page.route,
                    title = page.title,
                    stepConfig = null,
                    containers = emptyList(),
                    variants = recorder.variantsOf(page.id),
                    skippedVariants = recorder.skipped(page.id),
                )
            }
        val journeyNodes =
            journeys.filter { it.name in linkedJourneys }.map {
                ManifestNode(journeyNodeId(it.name), ManifestNode.JOURNEY, it.basePath, it.title, null, emptyList(), emptyList())
            }
        val sharedNode =
            if (edges.any { it.from == SHARED_NODE_ID }) {
                listOf(ManifestNode(SHARED_NODE_ID, ManifestNode.SHARED, null, SHARED_NODE_TITLE, null, emptyList(), emptyList()))
            } else {
                emptyList()
            }
        val erroredPages = recorder.errors.map { it.node }.toSet()
        val gaps =
            pages
                .filter { recorder.variantsOf(it.id).isEmpty() && it.id !in erroredPages }
                .map { ManifestGap(it.id, null, "never captured") }
        return JourneyMapManifest(
            journey = info,
            containers = emptyList(),
            nodes = sharedNode + pageNodes + journeyNodes,
            edges = merge(edges),
            gaps = gaps,
            errors = recorder.errors.toList(),
            entries = entries,
            unlistedLinks = unlisted.toList(),
        )
    }

    private fun edge(
        from: String,
        to: String,
        label: String,
    ) = ManifestEdge(from, to, label, null, ManifestEdge.OBSERVED)

    private fun merge(edges: List<ManifestEdge>) =
        edges.groupBy { it.from to it.to }.map { (_, group) ->
            val labels = group.map { it.label }.filter { it.isNotBlank() }.distinct()
            val label =
                if (labels.size > MAX_LABELS) {
                    labels.take(MAX_LABELS).joinToString(" / ") + " and ${labels.size - MAX_LABELS} more"
                } else {
                    labels.joinToString(" / ")
                }
            group.first().copy(label = label)
        }

    companion object {
        const val SHARED_NODE_ID = "shared:every-page"
        const val SHARED_NODE_TITLE = "Every page: header and footer"
        private const val MAX_LABELS = 3

        fun journeyNodeId(name: String) = "journey:$name"
    }
}
