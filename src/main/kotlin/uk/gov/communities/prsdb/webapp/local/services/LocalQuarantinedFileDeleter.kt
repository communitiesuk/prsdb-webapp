package uk.gov.communities.prsdb.webapp.local.services

import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Profile
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbScanProcessingService
import uk.gov.communities.prsdb.webapp.services.QuarantinedFileDeleter
import java.io.File

@PrsdbScanProcessingService
@Primary
@Profile("local")
class LocalQuarantinedFileDeleter : QuarantinedFileDeleter {
    override fun deleteFile(objectKey: String): Boolean {
        val localFile = File(".local-uploads/$objectKey")
        return localFile.exists() && localFile.delete()
    }
}
