package uk.gov.communities.prsdb.webapp.journeyMap.render

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyInfo
import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyMapManifest
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.SiteMap
import kotlin.test.assertEquals

class HtmlViewerWriterTests {
    private val writer = HtmlViewerWriter("<title>__TITLE__</title>")

    private fun manifest(
        name: String,
        title: String,
    ) = JourneyMapManifest(
        journey = JourneyInfo(name, title, "/", null, "2026-12-07T00:00:00Z", emptyMap()),
        containers = emptyList(),
        nodes = emptyList(),
        edges = emptyList(),
        gaps = emptyList(),
        errors = emptyList(),
    )

    @Test
    fun `the site map's page title is its own title`() {
        assertEquals("<title>Site map: landlord and public pages</title>", writer.render(manifest(SiteMap.NAME, SiteMap.TITLE), null))
    }

    @Test
    fun `a journey's page title says it is a journey map`() {
        assertEquals("<title>Update EPC journey map</title>", writer.render(manifest("updateEpc", "Update EPC"), null))
    }
}
