package uk.gov.communities.prsdb.webapp.performance

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OneLoginAuthenticationTests {
    @Test
    fun `callback redirect must target the expected path on the application origin`() {
        val origin = "https://app.example.test"
        assertTrue(OneLoginAuthentication.isExpectedCallbackDestination("/", origin, "/"))
        assertTrue(OneLoginAuthentication.isExpectedCallbackDestination("/team?secret=ignored", origin, "/team"))
        assertFalse(OneLoginAuthentication.isExpectedCallbackDestination("/login?error=secret", origin, "/"))
        assertFalse(OneLoginAuthentication.isExpectedCallbackDestination("https://other.example.test/", origin, "/"))
        assertFalse(OneLoginAuthentication.isExpectedCallbackDestination("not a valid URL", origin, "/"))
    }
}
