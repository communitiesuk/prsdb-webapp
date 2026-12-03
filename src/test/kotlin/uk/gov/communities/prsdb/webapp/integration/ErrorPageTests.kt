package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.ERROR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.CookiesController.Companion.COOKIES_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CustomErrorController.Companion.CYA_ERROR_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CustomErrorController.Companion.FILE_TOO_LARGE_ERROR_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CustomErrorController.Companion.NOTIFY_ALLOWLIST_ERROR_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.CustomErrorController.Companion.UPDATE_CONFLICT_ERROR_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ErrorPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.createValidPage
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ErrorPageTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `500 page renders when error controller path called`(page: Page) {
        navigator.navigate("/$ERROR_PATH_SEGMENT")
        val errorPage = createValidPage(page, ErrorPage::class)
        BaseComponent.assertThat(errorPage.heading).containsText("Sorry, there is a problem with the service")
    }

    @Test
    fun `file too large page renders when file too large controller path called`(page: Page) {
        navigator.navigate(FILE_TOO_LARGE_ERROR_ROUTE)
        val errorPage = createValidPage(page, ErrorPage::class)
        BaseComponent.assertThat(errorPage.heading).containsText("The file you selected was too large")
    }

    @Test
    fun `500 error page renders when CYA error controller path called`(page: Page) {
        navigator.navigate(CYA_ERROR_ROUTE)
        val errorPage = createValidPage(page, ErrorPage::class)
        BaseComponent.assertThat(errorPage.heading).containsText("Sorry, there is a problem with the service")
    }

    @Test
    fun `500 error page renders when update Update Conflict error controller path called`(page: Page) {
        navigator.navigate(UPDATE_CONFLICT_ERROR_ROUTE)
        val errorPage = createValidPage(page, ErrorPage::class)
        BaseComponent.assertThat(errorPage.heading).containsText("Sorry, there is a problem with the service")
    }

    @Test
    fun `notify allowlist error page renders when notify allowlist error controller path called`(page: Page) {
        navigator.navigate(NOTIFY_ALLOWLIST_ERROR_ROUTE)
        val errorPage = createValidPage(page, ErrorPage::class)
        BaseComponent.assertThat(errorPage.heading).containsText("There is a problem sending emails")
    }

    @Test
    fun `error page for a request rejected by the firewall has the same security headers as a normal page`(page: Page) {
        val normalPageResponse = navigator.navigate(COOKIES_ROUTE)!!
        val rejectedRequestResponse = navigator.navigate("/foo;bar")!!

        assertEquals(400, rejectedRequestResponse.status())
        SECURITY_HEADERS.forEach { header ->
            val normalPageHeader = assertNotNull(normalPageResponse.headerValue(header), "$header header missing from normal page")
            assertEquals(
                normalPageHeader.withoutNonce(),
                rejectedRequestResponse.headerValue(header)?.withoutNonce(),
                "$header header differs",
            )
        }
    }

    private fun String.withoutNonce() = replace(Regex("'nonce-[^']*'"), "'nonce-'")

    companion object {
        private val SECURITY_HEADERS =
            listOf(
                "Content-Security-Policy",
                "Permissions-Policy",
                "Cache-Control",
                "Pragma",
                "Expires",
                "X-Frame-Options",
                "X-Content-Type-Options",
                "X-XSS-Protection",
            )
    }
}
