package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import java.io.InputStream

interface FileUploader {
    // TODO PDJB-2537: Remove this when the PRESIGNED_POST_UPLOADS flag is removed
    fun uploadFile(
        objectKey: String,
        inputStream: InputStream,
        fileName: String?,
    ): UploadedFileLocator?

    fun getUploadedFileOrNull(objectKey: String): UploadedFileLocator?
}
