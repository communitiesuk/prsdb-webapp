package uk.gov.communities.prsdb.webapp.helpers

import jakarta.servlet.http.HttpServletRequest
import org.apache.commons.fileupload2.core.FileItemInput
import org.apache.commons.fileupload2.core.FileItemInputIterator
import org.apache.commons.io.FilenameUtils
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.validation.Validator
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.support.ServletUriComponentsBuilder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.helpers.MaximumLengthInputStream.Companion.withMaxLength
import uk.gov.communities.prsdb.webapp.helpers.extensions.FileItemInputIteratorExtensions.Companion.discardRemainingFields
import uk.gov.communities.prsdb.webapp.helpers.extensions.FileItemInputIteratorExtensions.Companion.getFirstFileField
import uk.gov.communities.prsdb.webapp.journeys.FormData
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.UploadFormViewModel
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.S3PostPolicySigner
import uk.gov.communities.prsdb.webapp.services.UploadService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.UploadedObjectKeyParameterService
import java.nio.file.InvalidPathException
import java.time.Duration

@PrsdbWebService
class CertificateUploadHelper(
    private val fileUploadCookieService: FileUploadCookieService,
    private val uploadService: UploadService,
    private val validator: Validator,
    private val uploadedFileIdService: UploadedFileIdService,
    private val s3PostPolicySigner: S3PostPolicySigner,
    private val httpServletRequest: HttpServletRequest,
    @Value("\${aws.s3.quarantineBucket}") private val quarantineBucketName: String,
    @Value("\${aws.s3.quarantineUploadUrl}") private val quarantineUploadUrl: String,
    @Value("\${aws.s3.signatureDuration}") private val signatureDuration: Duration,
) {
    // TODO PDJB-2537: Remove this, isFileValid and uploadFile when the PRESIGNED_POST_UPLOADS flag is removed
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

        return UploadCertificateFormModel.fromUploadedFile(file, request.contentLengthLong).toPageData()
    }

    fun createUploadForm(stepName: String): UploadFormViewModel {
        val uploadToken = fileUploadCookieService.addFileUploadCookieToResponse()
        val keyPrefix = CertificateFilenameHelper.getUploadKeyPrefix(stepName, uploadToken)
        // S3 adds these to the redirect, so ones from an earlier upload must not be passed on
        val completionUrl =
            ServletUriComponentsBuilder
                .fromRequest(httpServletRequest)
                .replaceQueryParam(UploadedObjectKeyParameterService.PARAMETER_NAME)
                .replaceQueryParam(S3_BUCKET_PARAMETER)
                .replaceQueryParam(S3_ETAG_PARAMETER)
                .build()
                .toUriString()

        val fields =
            s3PostPolicySigner.createFormFields(
                quarantineBucketName,
                keyPrefix,
                UploadCertificateFormModel.maxContentLength.toLong(),
                completionUrl,
                signatureDuration,
            )
        return UploadFormViewModel(quarantineUploadUrl, fields)
    }

    fun completeUpload(
        objectKey: String,
        stepName: String,
    ): FormData {
        val fileName = objectKey.substringAfterLast('/')
        if (fileName.length > MAX_FILE_NAME_LENGTH) {
            println("Rejected upload with a name longer than $MAX_FILE_NAME_LENGTH characters")
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "File name is longer than $MAX_FILE_NAME_LENGTH characters")
        }

        val formModel = UploadCertificateFormModel.fromFileName(fileName)
        val fileUploadId =
            if (!validator.validateObject(formModel).hasErrors() && isKeyIssuedToThisUser(objectKey, stepName)) {
                uploadService.saveUploadedFileOrNull(objectKey, FilenameUtils.getExtension(fileName), fileName)?.id
            } else {
                null
            }
        uploadedFileIdService.recordUploadedFileId(fileUploadId)

        return formModel.toPageData()
    }

    private fun isKeyIssuedToThisUser(
        objectKey: String,
        stepName: String,
    ): Boolean {
        val uploadToken = fileUploadCookieService.getTokenFromRequestOrNull() ?: return false
        return objectKey.startsWith(CertificateFilenameHelper.getUploadKeyPrefix(stepName, uploadToken)) &&
            fileUploadCookieService.useTokenIfValid(uploadToken)
    }

    private fun isFileValid(
        file: FileItemInput,
        fileLength: Long,
    ): Boolean {
        val fileFormModel = UploadCertificateFormModel.fromUploadedFile(file, fileLength)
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

        private const val S3_BUCKET_PARAMETER = "bucket"
        private const val S3_ETAG_PARAMETER = "etag"
    }
}
