package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyInfo
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestEdge
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestEntry
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestError
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestGap
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestLink
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestNode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SiteMapAssemblerTests {
    private val origin = "http://localhost:8080"
    private val dashboardUrl = "$origin/landlord/dashboard"
    private val pages =
        listOf(
            SitePage("dashboard", "Dashboard", "/landlord/dashboard"),
            SitePage("propertyDetails", "Property details", "/landlord/property-details/{propertyOwnershipId}"),
            SitePage("cookies", "Cookies", "/landlord/cookies"),
        )
    private val journeys = listOf(JourneyRef("updateEpc", "Update EPC", "/landlord/property-details/1/update-epc"))
    private val classifier = LinkClassifier(origin, pages, journeys, ignoredPrefixes = emptyList())
    private val info = JourneyInfo(SiteMap.NAME, SiteMap.TITLE, "/", null, "2026-12-07T00:00:00Z", emptyMap())
    private val recorder = SiteMapRecorder(maxVariants = 40) { pageId, number -> CapturedImages("img/$pageId/v$number.jpg", null, null) }

    private fun assemble(entries: List<ManifestEntry> = emptyList()) =
        SiteMapAssembler(classifier).assemble(info, pages, journeys, recorder, entries)

    private fun link(
        path: String,
        text: String,
        shared: Boolean = false,
    ) = CapturedLink("$origin$path", text, shared)

    @Test
    fun `captured pages become page nodes with their variants and route`() {
        recorder.recordVariant("dashboard", "h1", emptyList())

        val dashboard = assemble().nodes.single { it.id == "dashboard" }

        assertEquals(ManifestNode.PAGE, dashboard.kind)
        assertEquals("/landlord/dashboard", dashboard.route)
        assertEquals("Dashboard", dashboard.title)
        assertEquals(listOf("img/dashboard/v1.jpg"), dashboard.variants.map { it.image })
    }

    @Test
    fun `a listed page that was never captured is a gap`() {
        recorder.recordVariant("dashboard", "h1", emptyList())
        recorder.recordError("propertyDetails", "http-500", "Server error")

        val gaps = assemble().gaps

        assertEquals(listOf(ManifestGap("cookies", null, "never captured")), gaps)
    }

    @Test
    fun `content links become arrows between pages and to journey nodes`() {
        recorder.recordLinks(
            "dashboard",
            dashboardUrl,
            listOf(link("/landlord/property-details/7", "View property"), link("/landlord/property-details/1/update-epc", "Change")),
        )

        val manifest = assemble()

        assertEquals(
            listOf(
                ManifestEdge("dashboard", "propertyDetails", "View property", null, ManifestEdge.OBSERVED),
                ManifestEdge("dashboard", "journey:updateEpc", "Change", null, ManifestEdge.OBSERVED),
            ),
            manifest.edges,
        )
        val journeyNode = manifest.nodes.single { it.id == "journey:updateEpc" }
        assertEquals(ManifestNode.JOURNEY, journeyNode.kind)
        assertEquals("Update EPC", journeyNode.title)
        assertEquals("/landlord/property-details/1/update-epc", journeyNode.route)
    }

    @Test
    fun `header and footer links come from the shared node once`() {
        recorder.recordLinks("dashboard", dashboardUrl, listOf(link("/landlord/cookies", "Cookies", shared = true)))
        recorder.recordLinks(
            "propertyDetails",
            "$origin/landlord/property-details/1",
            listOf(link("/landlord/cookies", "Cookies", shared = true)),
        )

        val manifest = assemble()

        assertEquals(listOf(ManifestEdge("shared:every-page", "cookies", "Cookies", null, ManifestEdge.OBSERVED)), manifest.edges)
        assertEquals(listOf(ManifestNode.SHARED), manifest.nodes.filter { it.id == "shared:every-page" }.map { it.kind })
    }

    @Test
    fun `repeated links between the same pages are merged with their distinct labels`() {
        recorder.recordLinks(
            "dashboard",
            dashboardUrl,
            listOf(
                link("/landlord/property-details/1", "View"),
                link("/landlord/property-details/2", "Details"),
                link("/landlord/property-details/3", "View"),
            ),
        )

        assertEquals(listOf("View / Details"), assemble().edges.map { it.label })
    }

    @Test
    fun `unlisted local links are listed once per page`() {
        recorder.recordLinks(
            "dashboard",
            dashboardUrl,
            listOf(link("/landlord/somewhere", "Somewhere"), link("/landlord/somewhere", "Somewhere")),
        )

        assertEquals(listOf(ManifestLink("dashboard", "/landlord/somewhere", "Somewhere")), assemble().unlistedLinks)
    }

    @Test
    fun `entries and errors are passed through`() {
        val entries = listOf(ManifestEntry("dashboard", "Signed in"))
        recorder.recordError("cookies", "http-500", "Server error")

        val manifest = assemble(entries)

        assertEquals(entries, manifest.entries)
        assertEquals(listOf(ManifestError("cookies", "http-500", "Server error")), manifest.errors)
        assertTrue(manifest.gaps.none { it.node == "cookies" })
    }
}
