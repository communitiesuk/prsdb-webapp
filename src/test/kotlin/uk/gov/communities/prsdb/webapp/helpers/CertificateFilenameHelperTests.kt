package uk.gov.communities.prsdb.webapp.helpers

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CertificateFilenameHelperTests {
    private val journeyId = "journey-id"
    private val stepName = "gas-safety-certificate-file-upload"

    @Test
    fun `isCertFilenameForJourneyStep accepts a filename created for the journey step with a member id`() {
        val objectKey = CertificateFilenameHelper.getCertFilename(journeyId, stepName, "3")

        assertTrue(CertificateFilenameHelper.isCertFilenameForJourneyStep(objectKey, journeyId, stepName))
    }

    @Test
    fun `isCertFilenameForJourneyStep accepts a filename created for the journey step without a member id`() {
        val objectKey = CertificateFilenameHelper.getCertFilename(journeyId, stepName, null)

        assertTrue(CertificateFilenameHelper.isCertFilenameForJourneyStep(objectKey, journeyId, stepName))
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
        strings = [
            "certificateUpload.other-journey-id.gas-safety-certificate-file-upload.1",
            "certificateUpload.journey-id-2.gas-safety-certificate-file-upload.1",
            "certificateUpload.journey-id.eicr-file-upload.1",
            "certificateUpload.journey-id.gas-safety-certificate-file-upload-2.1",
            "gas-safety",
        ],
    )
    fun `isCertFilenameForJourneyStep rejects a filename created elsewhere`(objectKey: String) {
        assertFalse(CertificateFilenameHelper.isCertFilenameForJourneyStep(objectKey, journeyId, stepName))
    }
}
