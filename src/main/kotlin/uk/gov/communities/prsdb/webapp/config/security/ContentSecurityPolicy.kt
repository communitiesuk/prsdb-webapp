package uk.gov.communities.prsdb.webapp.config.security

import uk.gov.communities.prsdb.webapp.constants.PLAUSIBLE_URL
import java.net.URI

class ContentSecurityPolicy(
    uploadUrl: String,
) {
    val directives: String = buildDirectives(originOrNull(uploadUrl))

    companion object {
        private fun buildDirectives(uploadOrigin: String?): String {
            val uploadSource = uploadOrigin?.let { " $it" } ?: ""
            return "default-src 'self'; " +
                "script-src 'self' 'nonce-' $PLAUSIBLE_URL; " +
                "connect-src 'self' $PLAUSIBLE_URL$uploadSource; " +
                "img-src 'self'; " +
                "style-src 'self'; " +
                "object-src 'none'; base-uri 'none'; frame-ancestors 'none'; " +
                // Certificate upload forms submit to the quarantine bucket
                "form-action 'self'$uploadSource " +
                // Form submissions can redirect to these external services:
                // - GOV.UK One Login (signing in and out)
                "https://*.account.gov.uk " +
                // - Internal access (signing in and out)
                "https://*.service.security.gov.uk " +
                // - GOV.UK Pay (starting a payment)
                "https://*.payments.service.gov.uk " +
                // - Encoded PayNow (starting a payment)
                "https://*.encoded.services;"
        }

        private fun originOrNull(url: String): String? {
            val uri = URI.create(url)
            return if (uri.scheme != null && uri.host != null) "${uri.scheme}://${uri.host}" else null
        }
    }
}
