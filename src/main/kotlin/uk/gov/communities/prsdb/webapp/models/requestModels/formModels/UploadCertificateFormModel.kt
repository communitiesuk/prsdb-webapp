package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import org.apache.commons.fileupload2.core.FileItemInput
import org.apache.commons.io.FilenameUtils
import org.springframework.http.MediaTypeFactory
import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.DelegatedPropertyConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy
import kotlin.math.pow

@IsValidPrioritised
open class UploadCertificateFormModel : FormModel {
    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                // This message is never shown to users, as when this form model fails validation a subclass will be re-validated and used instead
                messageKey = "forms.uploadCertificate.error.missing.placeholder",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isNameNotBlank",
            ),
            ConstraintDescriptor(
                messageKey = "forms.uploadCertificate.error.wrongType",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isFileTypeValid",
            ),
            ConstraintDescriptor(
                messageKey = "forms.uploadCertificate.error.tooBig",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isContentLengthValid",
            ),
        ],
    )
    open val certificate: Nothing? = null

    var name: String = ""

    var contentType: String = ""

    var contentLength: Long = 0

    fun isNameNotBlank() = name.isNotBlank()

    fun isFileTypeValid(): Boolean {
        if (name.isBlank()) return true

        val extension = FilenameUtils.getExtension(name).lowercase()
        val hasValidExtension = extension in validExtensions
        val hasValidMimeType = contentType in validMimeTypes

        return hasValidExtension && hasValidMimeType
    }

    fun isContentLengthValid() = name.isBlank() || !isFileTypeValid() || contentLength <= maxContentLength

    companion object {
        private val validExtensions = listOf("pdf", "png", "jpeg", "jpg")
        val validMimeTypes = listOf("application/pdf", "image/png", "image/jpeg")
        val maxContentLength = 15 * 1024.0.pow(2) // 15MB

        // TODO PDJB-2537: Remove this when the PRESIGNED_POST_UPLOADS flag is removed
        fun fromUploadedFile(
            fileItemInput: FileItemInput,
            fileLength: Long,
        ): UploadCertificateFormModel =
            UploadCertificateFormModel().apply {
                this.name = fileItemInput.name
                this.contentType = fileItemInput.contentType
                this.contentLength = fileLength
            }

        // S3 enforces the size limit when the file is uploaded, so the content length isn't checked again
        fun fromFileName(name: String): UploadCertificateFormModel =
            UploadCertificateFormModel().apply {
                this.name = name
                this.contentType = MediaTypeFactory.getMediaType(name).map { it.toString() }.orElse("")
            }
    }
}
