package uk.gov.communities.prsdb.webapp.integration.journeyMap.siteMap

import com.microsoft.playwright.Page
import uk.gov.communities.prsdb.webapp.controllers.LandlordController
import uk.gov.communities.prsdb.webapp.integration.journeyMap.JourneyMapHarness
import uk.gov.communities.prsdb.webapp.integration.journeyMap.JourneyMapSettings
import uk.gov.communities.prsdb.webapp.integration.journeyMap.descriptors.JourneyDescriptors
import uk.gov.communities.prsdb.webapp.integration.journeyMap.output.GenerationResult
import uk.gov.communities.prsdb.webapp.integration.journeyMap.output.JourneyMapGenerator
import uk.gov.communities.prsdb.webapp.integration.journeyMap.output.MapOutputWriter
import uk.gov.communities.prsdb.webapp.integration.journeyMap.registry.JourneyMapRegistry
import uk.gov.communities.prsdb.webapp.integration.journeyMap.walker.JourneyWalker
import uk.gov.communities.prsdb.webapp.integration.journeyMap.walker.ScreenshotRenderer
import uk.gov.communities.prsdb.webapp.integration.journeyMap.walker.VariantRenderer
import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyInfo
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestCondition
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.JourneyRef
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.LinkClassifier
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.LinkTarget
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.RoutePattern
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.SiteMap
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.SiteMapAssembler
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.SiteMapRecorder
import java.nio.file.Files
import java.time.Duration
import java.time.Instant

class SiteMapGenerator(
    private val harness: JourneyMapHarness,
    private val page: Page,
    private val settings: JourneyMapSettings,
) {
    private val pagesById = SiteMapDescriptors.pages.associateBy { it.id }
    private val patterns = SiteMapDescriptors.pages.associate { it.id to RoutePattern(it.route) }

    fun generate(writeOutput: Boolean = true): GenerationResult {
        val started = System.nanoTime()
        val outputDir = settings.outputDir.resolve(SiteMap.NAME)
        if (writeOutput) {
            outputDir.toFile().deleteRecursively()
            Files.createDirectories(outputDir)
        }
        page.setViewportSize(DESKTOP_WIDTH, DESKTOP_HEIGHT)
        val walker = JourneyWalker(page, harness.port)
        val renderer =
            if (writeOutput && settings.screenshots) ScreenshotRenderer(page, outputDir, settings.mobile) else VariantRenderer.NONE
        val recorder = SiteMapRecorder(MAX_VARIANTS) { pageId, number -> renderer.capture(pageId, number) }
        val journeys = JourneyDescriptors.all.map { JourneyRef(it.name, it.title, it.basePath) }
        val classifier = LinkClassifier(walker.origin, SiteMapDescriptors.pages, journeys, SiteMapDescriptors.ignoredPrefixes)
        var featureFlags = emptyMap<String, Boolean>()
        SiteMapDescriptors.states.forEach { state ->
            harness.resetDatabase(state.seedScripts)
            walker.databaseWasReset()
            harness.applyBaseFeatureFlags()
            if (featureFlags.isEmpty()) featureFlags = harness.featureFlagStates()
            JourneyMapRegistry.applyDefaults(harness)
            state.arrange(harness)
            walker.clearCookies()
            try {
                captureState(state, walker, recorder, classifier)
            } catch (exception: Exception) {
                val pageId = state.captures.firstOrNull()?.pageId ?: SiteMap.NAME
                recorder.recordError(pageId, "exception", "${state.label}: ${exception.message}")
            }
        }
        val info = JourneyInfo(SiteMap.NAME, SiteMap.TITLE, "/", JourneyMapGenerator.gitCommit(), Instant.now().toString(), featureFlags)
        val manifest =
            SiteMapAssembler(classifier).assemble(info, SiteMapDescriptors.pages, journeys, recorder, SiteMapDescriptors.entries)
        if (writeOutput) MapOutputWriter(page, settings.nodeModules).write(manifest, outputDir, walker.origin)
        return GenerationResult(manifest, emptySet(), Duration.ofNanos(System.nanoTime() - started))
    }

    private fun captureState(
        state: SiteMapState,
        walker: JourneyWalker,
        recorder: SiteMapRecorder,
        classifier: LinkClassifier,
    ) {
        if (state.signedIn) walker.navigate(LandlordController.LANDLORD_DASHBOARD_URL)
        val queue = ArrayDeque(state.captures)
        val queued = state.captures.map { it.pageId }.toMutableSet()
        while (queue.isNotEmpty()) {
            val capture = queue.removeFirst()
            val sitePage = pagesById.getValue(capture.pageId)
            val navigation = walker.navigate(capture.url)
            if (navigation.status != sitePage.expectedStatus) {
                recorder.recordError(sitePage.id, "http-${navigation.status}", "${state.label}: ${capture.url}")
                continue
            }
            if (!patterns.getValue(sitePage.id).matches(navigation.url)) {
                recorder.recordError(sitePage.id, "redirect", "${state.label}: ${capture.url} went to ${navigation.url}")
                continue
            }
            val snapshot = walker.discoverSitePage()
            recorder.recordLinks(sitePage.id, navigation.url, snapshot.links)
            val conditions = listOf(ManifestCondition(DATA_CONDITION, state.label))
            if (snapshot.tabs.isEmpty()) {
                recorder.recordVariant(sitePage.id, walker.signature(), conditions)
            } else {
                snapshot.tabs.forEach { tab ->
                    walker.selectTab(tab.id)
                    val tabConditions = conditions + ManifestCondition(TAB_CONDITION, tab.text)
                    recorder.recordVariant(sitePage.id, "${walker.signature()}|tab:${tab.id}", tabConditions)
                }
            }
            snapshot.links.filterNot { it.shared }.forEach { link ->
                val target = classifier.classify(link.href, navigation.url)
                if (target is LinkTarget.Page && queued.add(target.id)) queue.addLast(SiteMapCapture(target.id, link.href))
            }
        }
    }

    companion object {
        private const val MAX_VARIANTS = 60
        private const val DESKTOP_WIDTH = 1280
        private const val DESKTOP_HEIGHT = 800
        private const val DATA_CONDITION = "Data"
        private const val TAB_CONDITION = "Tab"
    }
}
