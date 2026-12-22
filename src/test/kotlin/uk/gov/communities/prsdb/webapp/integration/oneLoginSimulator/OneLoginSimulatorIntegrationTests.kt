package uk.gov.communities.prsdb.webapp.integration.oneLoginSimulator

import com.microsoft.playwright.Page
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.OneLoginClaimKeys.Companion.ADDRESS
import uk.gov.communities.prsdb.webapp.constants.OneLoginClaimKeys.Companion.CORE_IDENTITY
import uk.gov.communities.prsdb.webapp.constants.OneLoginClaimKeys.Companion.RETURN_CODE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.OneLoginSimulatorPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.PrivacyNoticePageLandlordRegistration
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OneLoginSimulatorIntegrationTests : OneLoginSimulatorIntegrationTestBase() {
    @Test
    fun `seeded landlord can access the dashboard through the official simulator`(page: Page) {
        navigator.navigateToLandlordDashboard()
        assertTrue(page.url().startsWith(simulator.baseUrl), "Expected simulator page but was ${page.url()}")

        val simulatorPage = OneLoginSimulatorPage(page)
        simulatorPage.submitSubject(SEEDED_LANDLORD_SUBJECT)

        val dashboard = BasePage.Companion.assertPageIs(page, LandlordDashboardPage::class)
        val heading = dashboard.dashboardBannerHeading
        assertTrue(heading.getText().contains("Alexander Smith"))
    }

    @Test
    fun `seeded landlord visiting the root is redirected to the landlord dashboard`(page: Page) {
        navigator.navigate("/")
        assertTrue(page.url().startsWith(simulator.baseUrl), "Expected simulator page but was ${page.url()}")

        OneLoginSimulatorPage(page).submitSubject(SEEDED_LANDLORD_SUBJECT)

        BasePage.Companion.assertPageIs(page, LandlordDashboardPage::class)
    }

    @Test
    fun `unregistered user visiting the root is redirected to landlord registration`(page: Page) {
        navigator.navigate("/")
        assertTrue(page.url().startsWith(simulator.baseUrl), "Expected simulator page but was ${page.url()}")

        OneLoginSimulatorPage(page).submitSubject(UNREGISTERED_SUBJECT)

        BasePage.Companion.assertPageIs(page, PrivacyNoticePageLandlordRegistration::class)
    }

    // Deployed environments rewrite "/" on the landlord domain to "/landlord"
    @Test
    fun `unregistered user visiting the landlord root is redirected to landlord registration`(page: Page) {
        navigator.navigate("/landlord")
        assertTrue(page.url().startsWith(simulator.baseUrl), "Expected simulator page but was ${page.url()}")

        OneLoginSimulatorPage(page).submitSubject(UNREGISTERED_SUBJECT)

        BasePage.Companion.assertPageIs(page, PrivacyNoticePageLandlordRegistration::class)
    }

    @Test
    fun `identity verification authorization request includes the expected claims`(page: Page) {
        page.navigate("http://localhost:$port/id-verification/oauth2/authorize/one-login")
        assertTrue(page.url().startsWith(simulator.baseUrl), "Expected simulator page but was ${page.url()}")

        val simulatorPage = OneLoginSimulatorPage(page)

        assertEquals("[\"Cl.Cm.P2\"]", simulatorPage.vtrValue)
        assertEquals(
            setOf(CORE_IDENTITY, ADDRESS, RETURN_CODE),
            simulatorPage.userInfoClaimNames,
        )

        simulatorPage.submitIdentityVerificationFixture(
            subject = SEEDED_LANDLORD_SUBJECT,
            coreIdentity = readResource("one-login-simulator/core-identity.json"),
            address = readResource("one-login-simulator/address.json"),
            returnCodes = readResource("one-login-simulator/return-codes.json"),
        )

        page.waitForURL("http://localhost:$port/**")
        navigator.navigateToLandlordDashboard()
        BasePage.Companion.assertPageIs(page, LandlordDashboardPage::class)
    }

    companion object {
        private const val SEEDED_LANDLORD_SUBJECT = "urn:fdc:gov.uk:2022:UVWXY"
        private const val UNREGISTERED_SUBJECT = "urn:fdc:gov.uk:2022:UNREGISTERED"

        private fun readResource(path: String): String {
            return ClassLoader.getSystemResource(path)?.readText() ?: error("Missing resource $path")
        }
    }
}
