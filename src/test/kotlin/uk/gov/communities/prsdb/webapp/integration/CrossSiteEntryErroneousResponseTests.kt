package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.APIResponse
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.RequestOptions
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Profile
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseBody
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController.Companion.CROSS_SITE_ENTRY_ROUTE
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A profile rather than an import, as FeatureFlagConfig's component scan would add the controller to every test's context
private const val ERRONEOUS_CONTROLLER_PROFILE = "erroneous-cross-site-entry-controller"

@ActiveProfiles(profiles = [ERRONEOUS_CONTROLLER_PROFILE])
class CrossSiteEntryErroneousResponseTests : IntegrationTest() {
    @Test
    fun `a cross-site entry endpoint that returns content gets a bodiless server error without a session cookie`(page: Page) {
        val response = page.request().post("http://localhost:$port$CONTENT_ROUTE", RequestOptions.create().setMaxRedirects(0))

        assertBodilessServerErrorWithoutSessionCookie(response)
    }

    @Test
    fun `a cross-site entry endpoint that throws an exception gets a bodiless server error without a session cookie`(page: Page) {
        val response = page.request().post("http://localhost:$port$EXCEPTION_ROUTE", RequestOptions.create().setMaxRedirects(0))

        assertBodilessServerErrorWithoutSessionCookie(response)
    }

    private fun assertBodilessServerErrorWithoutSessionCookie(response: APIResponse) {
        assertEquals(500, response.status())
        assertTrue(response.body().isEmpty())
        assertNull(response.headers()["set-cookie"])
        response.dispose()
    }

    @Profile(ERRONEOUS_CONTROLLER_PROFILE)
    @PrsdbController
    @RequestMapping(CROSS_SITE_ENTRY_ROUTE)
    class ErroneousCrossSiteEntryController {
        // Bigger than Tomcat's 8KB response buffer, so it would be committed without RedirectOnlyFilter
        @PostMapping(CONTENT_ROUTE_SEGMENT)
        @ResponseBody
        fun returnContent(): String = "a".repeat(10_000)

        @PostMapping(EXCEPTION_ROUTE_SEGMENT)
        fun throwException(): Nothing = throw IllegalStateException("Erroneous cross-site entry endpoint")
    }

    companion object {
        private const val CONTENT_ROUTE_SEGMENT = "/erroneous/content"
        private const val EXCEPTION_ROUTE_SEGMENT = "/erroneous/exception"
        private const val CONTENT_ROUTE = "$CROSS_SITE_ENTRY_ROUTE$CONTENT_ROUTE_SEGMENT"
        private const val EXCEPTION_ROUTE = "$CROSS_SITE_ENTRY_ROUTE$EXCEPTION_ROUTE_SEGMENT"
    }
}
