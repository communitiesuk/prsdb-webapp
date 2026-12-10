package uk.gov.communities.prsdb.webapp.helpers.extensions

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS

class AdsUserEmailExtensionsTests {
    @Test
    fun `orAdsUserSentinel returns the email address when there is one`() {
        assertEquals("user@example.com", "user@example.com".orAdsUserSentinel())
    }

    @Test
    fun `orAdsUserSentinel returns the ADS user sentinel address when the email address is null`() {
        val email: String? = null

        assertEquals(ADS_USER_SENTINEL_EMAIL_ADDRESS, email.orAdsUserSentinel())
    }
}
