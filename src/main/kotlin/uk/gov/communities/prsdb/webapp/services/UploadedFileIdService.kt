package uk.gov.communities.prsdb.webapp.services

import org.springframework.web.context.annotation.RequestScope
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService

@PrsdbWebService
@RequestScope
class UploadedFileIdService {
    private var uploadedFileId: Long? = null

    fun recordUploadedFileId(fileUploadId: Long?) {
        uploadedFileId = fileUploadId
    }

    fun getUploadedFileIdOrNull(): Long? = uploadedFileId
}
