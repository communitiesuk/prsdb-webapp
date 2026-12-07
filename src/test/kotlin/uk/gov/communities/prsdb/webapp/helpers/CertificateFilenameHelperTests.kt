package uk.gov.communities.prsdb.webapp.helpers

import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class CertificateFilenameHelperTests {
    @Test
    fun `getCertFilename prefixes the step name and ends with a UUID`() {
        val filename = CertificateFilenameHelper.getCertFilename("gas-safety-certificate-upload")

        val prefix = "certificateUpload.gas-safety-certificate-upload."
        assertTrue(filename.startsWith(prefix))
        UUID.fromString(filename.removePrefix(prefix))
    }

    @Test
    fun `getCertFilename returns a different key for each call with the same step name`() {
        val first = CertificateFilenameHelper.getCertFilename("gas-safety-certificate-upload")
        val second = CertificateFilenameHelper.getCertFilename("gas-safety-certificate-upload")

        assertNotEquals(first, second)
    }
}
