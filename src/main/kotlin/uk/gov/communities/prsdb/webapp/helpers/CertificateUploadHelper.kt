package uk.gov.communities.prsdb.webapp.helpers

import jakarta.servlet.http.HttpServletRequest
import org.apache.commons.fileupload2.core.FileItemInput
import org.apache.commons.fileupload2.core.FileItemInputIterator
import org.apache.commons.io.FilenameUtils
import org.springframework.http.HttpStatus
import org.springframework.validation.Validator
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.helpers.MaximumLengthInputStream.Companion.withMaxLength
import uk.gov.communities.prsdb.webapp.helpers.extensions.FileItemInputIteratorExtensions.Companion.discardRemainingFields
import uk.gov.communities.prsdb.webapp.helpers.extensions.FileItemInputIteratorExtensions.Companion.getFirstFileField
import uk.gov.communities.prsdb.webapp.journeys.FormData
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import java.nio.file.InvalidPathException

@PrsdbWebService
class CertificateUploadHelper(
    private val fileUploadCookieService: FileUploadCookieService,
    private val uploadService: UploadService,
    private val validator: Validator,
    private val uploadedFileIdService: UploadedFileIdService,
) {
    fun uploadFileAndReturnFormModel(
        uploadFileObjectKey: String,
        fileInputIterator: FileItemInputIterator,
        token: String,
        request: HttpServletRequest,
    ): FormData {
        fileUploadCookieService.validateAndUseToken(token)

        val file =
            fileInputIterator.getFirstFileField()
                ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Not a valid multipart file upload request")

        val fileName =
            try {
                file.name
            } catch (ex: InvalidPathException) {
                println("Rejected file upload with an invalid name at index: ${ex.index}")
                throw ResponseStatusException(HttpStatus.BAD_REQUEST, "File name is invalid")
            }

        if ((fileName?.length ?: 0) > MAX_FILE_NAME_LENGTH) {
            println("Rejected file upload with a name longer than $MAX_FILE_NAME_LENGTH characters")
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "File name is longer than $MAX_FILE_NAME_LENGTH characters")
        }

        val fileUploadId =
            if (isFileValid(file, request.contentLengthLong)) {
                uploadFile(uploadFileObjectKey, file, request.contentLengthLong)?.id
            } else {
                null
            }
        uploadedFileIdService.recordUploadedFileId(fileUploadId)

        fileInputIterator.discardRemainingFields()

        return UploadCertificateFormModel
            .fromUploadedFile(
                file,
                request.contentLengthLong,
                fileUploadId == null,
            ).toPageData()
    }

    private fun isFileValid(
        file: FileItemInput,
        fileLength: Long,
    ): Boolean {
        val fileFormModel = UploadCertificateFormModel.fromUploadedFileMetadata(file, fileLength)
        return !validator.validateObject(fileFormModel).hasErrors()
    }

    private fun uploadFile(
        uploadFileObjectKey: String,
        file: FileItemInput,
        fileLength: Long,
    ): FileUpload? =
        uploadService.uploadFile(
            uploadFileObjectKey,
            file.inputStream.withMaxLength(fileLength),
            FilenameUtils.getExtension(file.name),
            file.name,
        )

    companion object {
        // Matches the length of the file_upload.file_name column
        const val MAX_FILE_NAME_LENGTH = 255

        fun annotateFormDataForMetadataOnlyFileUpload(formData: FormData): FormData =
            // We must ensure that we can distinguish between a metadata-only file upload and a normal file upload when
            // postJourneyData() is used for a file upload endpoint.
            formData + (UploadCertificateFormModel::isUserSubmittedMetadataOnly.name to true)
    }
}
