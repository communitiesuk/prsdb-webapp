package uk.gov.communities.prsdb.webapp.config.security

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ContentSecurityPolicyTests {
    @Test
    fun `directives allow connecting and submitting forms to the origin of an absolute upload URL`() {
        // Act
        val directives = ContentSecurityPolicy("https://bucket.s3.eu-west-2.amazonaws.com").directives

        // Assert
        assertTrue(directives.contains("connect-src 'self' https://plausible.io https://bucket.s3.eu-west-2.amazonaws.com; "))
        assertTrue(directives.contains("form-action 'self' https://bucket.s3.eu-west-2.amazonaws.com https://*.account.gov.uk "))
    }

    @Test
    fun `directives are unchanged for a relative upload URL`() {
        // Act
        val directives = ContentSecurityPolicy("/local/s3/bucket").directives

        // Assert
        assertEquals(
            "default-src 'self'; " +
                "script-src 'self' 'nonce-' https://plausible.io; " +
                "connect-src 'self' https://plausible.io; " +
                "img-src 'self'; " +
                "style-src 'self'; " +
                "object-src 'none'; base-uri 'none'; frame-ancestors 'none'; " +
                "form-action 'self' https://*.account.gov.uk https://*.service.security.gov.uk " +
                "https://*.payments.service.gov.uk https://*.encoded.services;",
            directives,
        )
    }
}
