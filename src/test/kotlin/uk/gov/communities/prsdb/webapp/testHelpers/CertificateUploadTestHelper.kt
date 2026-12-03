package uk.gov.communities.prsdb.webapp.testHelpers

import uk.gov.communities.prsdb.webapp.journeys.FormData
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CertificateUploadTestHelper {
    companion object {
        // Every key that WebDataBinder would bind to fileUploadId, alongside the metadata the no-JS script legitimately sends
        const val FORGED_FILE_UPLOAD_ID_FORM_CONTENT =
            "name=cert.pdf&contentType=application%2Fpdf&contentLength=100&hasUploadFailed=false" +
                "&isUserSubmittedMetadataOnly=false&fileUploadId=42&%21fileUploadId=43&_fileUploadId=44"

        fun assertFileUploadIdRemovedAndMetadataKept(formData: FormData) {
            listOf("fileUploadId", "!fileUploadId", "_fileUploadId").forEach { key ->
                assertFalse(formData.containsKey(key), "Expected submitted form data not to contain $key")
            }
            assertEquals("cert.pdf", formData["name"])
            assertEquals("application/pdf", formData["contentType"])
            assertEquals("100", formData["contentLength"])
            assertEquals(true, formData["isUserSubmittedMetadataOnly"])
        }
    }
}
