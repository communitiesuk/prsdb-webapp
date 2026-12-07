package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class LinkClassifierTests {
    private val classifier =
        LinkClassifier(
            origin = "http://localhost:8080",
            pages =
                listOf(
                    SitePage("dashboard", "Dashboard", "/landlord/dashboard"),
                    SitePage("propertyDetails", "Property details", "/landlord/property-details/{propertyOwnershipId}"),
                    SitePage("registrationStart", "Start", "/landlord/register-as-a-landlord/start"),
                ),
            journeys =
                listOf(
                    JourneyRef("updateEpc", "Update EPC", "/landlord/property-details/1/update-epc"),
                    JourneyRef("landlordRegistration", "Register as a landlord", "/landlord/register-as-a-landlord"),
                ),
            ignoredPrefixes = listOf("/local-council", "/system-operator", "/assets"),
        )
    private val current = "http://localhost:8080/landlord/dashboard"

    @Test
    fun `links to listed pages are pages whatever their ids`() {
        assertEquals(
            LinkTarget.Page("propertyDetails"),
            classifier.classify("http://localhost:8080/landlord/property-details/7", current),
        )
    }

    @Test
    fun `listed pages win over journeys whose base path contains them`() {
        assertEquals(
            LinkTarget.Page("registrationStart"),
            classifier.classify("http://localhost:8080/landlord/register-as-a-landlord/start", current),
        )
    }

    @Test
    fun `links into a journey are journeys whatever their ids`() {
        assertEquals(
            LinkTarget.Journey("updateEpc"),
            classifier.classify("http://localhost:8080/landlord/property-details/9/update-epc/has-epc", current),
        )
    }

    @Test
    fun `external links, ignored areas and the current page are ignored`() {
        listOf(
            "https://www.gov.uk/help/cookies",
            "mailto:someone@example.com",
            "http://localhost:8080/local-council/dashboard",
            "http://localhost:8080/assets/images/x.png",
            "http://localhost:8080/landlord/dashboard#properties",
        ).forEach { assertEquals(LinkTarget.Ignored, classifier.classify(it, current), it) }
    }

    @Test
    fun `other local pages are unlisted`() {
        assertEquals(
            LinkTarget.Unlisted("/landlord/somewhere-else"),
            classifier.classify("http://localhost:8080/landlord/somewhere-else", current),
        )
    }

    @Test
    fun `pages that are not link targets are never matched`() {
        val errorPage = SitePage("accessDenied", "Access denied", "/landlord/property-details/1/update-epc", 403, linkable = false)
        val withErrorPage =
            LinkClassifier(
                "http://localhost:8080",
                listOf(errorPage),
                listOf(JourneyRef("updateEpc", "Update EPC", "/landlord/property-details/1/update-epc")),
                emptyList(),
            )

        assertEquals(
            LinkTarget.Journey("updateEpc"),
            withErrorPage.classify("http://localhost:8080/landlord/property-details/1/update-epc", current),
        )
    }
}
