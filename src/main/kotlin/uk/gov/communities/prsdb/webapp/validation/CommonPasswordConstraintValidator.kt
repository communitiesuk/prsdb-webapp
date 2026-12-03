package uk.gov.communities.prsdb.webapp.validation

import java.security.MessageDigest
import java.util.HexFormat

class CommonPasswordConstraintValidator : PropertyConstraintValidator {
    // Many passwords in the hash will also fail the password constraint validator, so will come up as an insecure password that way.
    // The hash contains all 100,000 passwords anyway so it doesn't break if we change our password constraints.
    override fun isValid(value: Any?): Boolean = value !is String || sha256Hex(value) !in commonPasswordHashes

    companion object {
        private const val COMMON_PASSWORD_HASHES_PATH = "/passwords/commonPasswordHashes.txt"

        // Load lazily into the singleton companion object so we don't load it again on every page load
        private val commonPasswordHashes: Set<String> by lazy {
            val stream =
                CommonPasswordConstraintValidator::class.java.getResourceAsStream(COMMON_PASSWORD_HASHES_PATH)
                    ?: throw IllegalStateException("Missing resource $COMMON_PASSWORD_HASHES_PATH")
            stream.bufferedReader().useLines { lines -> lines.filter { it.isNotBlank() }.toHashSet() }
        }

        private fun sha256Hex(value: String): String =
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)))
    }
}
