package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestCondition
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestError
import kotlin.test.assertEquals

class SiteMapRecorderTests {
    private val captured = mutableListOf<Pair<String, Int>>()

    private fun recorder(maxVariants: Int = 40) =
        SiteMapRecorder(maxVariants) { pageId, number ->
            captured += pageId to number
            CapturedImages("img/$pageId/v$number.jpg", null, null)
        }

    @Test
    fun `the same hash on a page is recorded once, whatever the state`() {
        val recorder = recorder()

        recorder.recordVariant("dashboard", "h1", listOf(ManifestCondition("Data", "Landlord has properties")))
        recorder.recordVariant("dashboard", "h1", listOf(ManifestCondition("Data", "Landlord has no properties")))

        assertEquals(1, recorder.variantsOf("dashboard").size)
        assertEquals(listOf("dashboard" to 1), captured)
    }

    @Test
    fun `variants beyond the cap are counted, not captured`() {
        val recorder = recorder(maxVariants = 1)

        recorder.recordVariant("dashboard", "h1", emptyList())
        recorder.recordVariant("dashboard", "h2", emptyList())

        assertEquals(1, recorder.variantsOf("dashboard").size)
        assertEquals(1, recorder.skipped("dashboard"))
        assertEquals(listOf("dashboard" to 1), captured)
    }

    @Test
    fun `links are kept per page without duplicates`() {
        val recorder = recorder()
        val link = CapturedLink("http://localhost/landlord/cookies", "Cookies", shared = true)

        recorder.recordLinks("dashboard", "http://localhost/landlord/dashboard", listOf(link))
        recorder.recordLinks("dashboard", "http://localhost/landlord/dashboard", listOf(link))

        assertEquals(listOf("http://localhost/landlord/dashboard" to link), recorder.linksOf("dashboard"))
    }

    @Test
    fun `errors are kept in order`() {
        val recorder = recorder()

        recorder.recordError("cookies", "http-500", "first")
        recorder.recordError("dashboard", "redirect", "second")

        assertEquals(
            listOf(ManifestError("cookies", "http-500", "first"), ManifestError("dashboard", "redirect", "second")),
            recorder.errors,
        )
    }
}
