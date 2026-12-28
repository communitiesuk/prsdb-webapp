package uk.gov.communities.prsdb.webapp.services

import org.springframework.beans.factory.annotation.Value
import software.amazon.awssdk.services.s3.S3Client
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbScanProcessingService

@PrsdbScanProcessingService
class AwsS3QuarantinedFileDeleter(
    private val s3Client: S3Client,
    @Value("\${aws.s3.quarantineBucket}")
    val quarantineBucketName: String,
) : QuarantinedFileDeleter {
    override fun deleteFile(objectKey: String): Boolean {
        val deleteResponse =
            s3Client
                .deleteObject { request ->
                    request.bucket(quarantineBucketName).key(objectKey)
                }

        return deleteResponse.sdkHttpResponse().isSuccessful
    }
}
