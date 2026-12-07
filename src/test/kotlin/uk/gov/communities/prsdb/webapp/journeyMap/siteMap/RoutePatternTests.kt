package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoutePatternTests {
    @Test
    fun `a placeholder matches any single path segment`() {
        val pattern = RoutePattern("/landlord/property-details/{propertyOwnershipId}")

        assertTrue(pattern.matches("/landlord/property-details/13"))
        assertFalse(pattern.matches("/landlord/property-details/13/update-epc"))
    }

    @Test
    fun `query strings fragments and trailing slashes are ignored`() {
        assertTrue(RoutePattern("/landlord/dashboard").matches("/landlord/dashboard/?page=2#tab"))
    }

    @Test
    fun `a journey base path with concrete ids matches the journey for any id and any step`() {
        val journey = RoutePattern.journey("/landlord/property-details/1/update-epc")

        assertTrue(journey.matches("/landlord/property-details/52/update-epc/has-epc"))
        assertTrue(journey.matches("/landlord/property-details/52/update-epc"))
        assertFalse(journey.matches("/landlord/property-details/52/update-epc-other"))
    }

    @Test
    fun `the path of a full url is taken from it`() {
        assertEquals("/landlord/dashboard", RoutePattern.pathOf("http://localhost:8080/landlord/dashboard?x=1#y"))
    }
}
