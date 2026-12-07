package uk.gov.communities.prsdb.webapp.helpers

import java.util.UUID

class CertificateFilenameHelper {
    companion object {
        fun getCertFilename(stepName: String): String = "certificateUpload.$stepName.${UUID.randomUUID()}"
    }
}
