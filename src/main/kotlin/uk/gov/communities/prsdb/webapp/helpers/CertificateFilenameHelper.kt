package uk.gov.communities.prsdb.webapp.helpers

class CertificateFilenameHelper {
    companion object {
        fun getCertFilename(
            journeyId: String,
            stepName: String,
            memberId: String?,
        ): String = getCertFilenamePrefix(journeyId, stepName) + (memberId ?: randomSuffix())

        fun isCertFilenameForJourneyStep(
            objectKey: String,
            journeyId: String,
            stepName: String,
        ): Boolean = objectKey.startsWith(getCertFilenamePrefix(journeyId, stepName))

        private fun getCertFilenamePrefix(
            journeyId: String,
            stepName: String,
        ): String = "certificateUpload.$journeyId.$stepName."

        private fun randomSuffix(): String {
            val allowedChars = ('a'..'z')
            return String(CharArray(5) { allowedChars.random() })
        }
    }
}
