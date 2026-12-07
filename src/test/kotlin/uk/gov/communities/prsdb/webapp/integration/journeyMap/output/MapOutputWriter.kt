package uk.gov.communities.prsdb.webapp.integration.journeyMap.output

import com.microsoft.playwright.Page
import kotlinx.serialization.json.Json
import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyMapManifest
import uk.gov.communities.prsdb.webapp.journeyMap.render.HtmlViewerWriter
import uk.gov.communities.prsdb.webapp.journeyMap.render.MermaidRenderer
import uk.gov.communities.prsdb.webapp.journeyMap.render.ReadmeRenderer
import uk.gov.communities.prsdb.webapp.journeyMap.render.ReportRenderer
import java.nio.file.Files
import java.nio.file.Path

class MapOutputWriter(
    private val page: Page,
    private val nodeModules: Path,
) {
    fun write(
        manifest: JourneyMapManifest,
        outputDir: Path,
        origin: String,
    ) {
        Files.writeString(outputDir.resolve("manifest.json"), prettyJson.encodeToString(manifest))
        Files.writeString(outputDir.resolve("README.md"), ReadmeRenderer().render(manifest))
        Files.writeString(outputDir.resolve("report.md"), ReportRenderer().render(manifest))
        val svg =
            try {
                MermaidSvgRenderer(page, origin, nodeModules)
                    .render(MermaidRenderer().render(manifest, htmlLabels = true, edgeIds = true), outputDir)
            } catch (exception: Exception) {
                println("[journey-map] Drawing the map failed: ${exception.message}")
                null
            }
        Files.writeString(outputDir.resolve("index.html"), HtmlViewerWriter().render(manifest, svg))
    }

    companion object {
        private val prettyJson =
            Json {
                prettyPrint = true
                encodeDefaults = true
            }
    }
}
