package uk.gov.communities.prsdb.webapp.services

import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import software.amazon.awssdk.core.async.BlockingInputStreamAsyncRequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.HeadObjectRequest
import software.amazon.awssdk.services.s3.model.S3Exception
import software.amazon.awssdk.transfer.s3.S3TransferManager
import software.amazon.awssdk.transfer.s3.model.Upload
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import java.io.InputStream
import java.time.Duration
import java.util.concurrent.TimeUnit

@PrsdbWebService
class AwsS3FileUploader(
    private val transferManager: S3TransferManager,
    private val s3Client: S3Client,
    @Value("\${aws.s3.quarantineBucket}")
    private val bucketName: String,
    private val subscribeTimeout: Duration = Duration.ofSeconds(10),
    private val completionTimeout: Duration = Duration.ofSeconds(60),
) : FileUploader {
    override fun getUploadedFileOrNull(objectKey: String): UploadedFileLocator? {
        val response =
            try {
                s3Client.headObject(HeadObjectRequest.builder().bucket(bucketName).key(objectKey).build())
            } catch (exception: S3Exception) {
                if (exception.statusCode() == HttpStatus.NOT_FOUND.value()) return null
                throw exception
            }

        return UploadedFileLocator(objectKey, response.eTag().removeSurrounding("\""), response.versionId())
    }

    // TODO PDJB-2537: Remove this, and the transfer manager and timeouts it uses, when the PRESIGNED_POST_UPLOADS flag is removed
    override fun uploadFile(
        objectKey: String,
        inputStream: InputStream,
        fileName: String?,
    ): UploadedFileLocator? {
        inputStream.use { input ->
            val requestBody = BlockingInputStreamAsyncRequestBody.builder().subscribeTimeout(subscribeTimeout).build()
            var upload: Upload? = null
            val response =
                try {
                    upload =
                        transferManager.upload { builder ->
                            builder
                                .requestBody(requestBody)
                                .putObjectRequest { request -> request.bucket(bucketName).key(objectKey) }
                                .build()
                        }

                    requestBody.writeInputStream(input)

                    upload
                        .completionFuture()
                        .orTimeout(completionTimeout.toMillis(), TimeUnit.MILLISECONDS)
                        .join()
                        .response()
                } catch (exception: Throwable) {
                    // An uncancelled upload keeps a CRT event loop reading a body that will never receive data
                    requestBody.cancel()
                    upload?.completionFuture()?.cancel(true)
                    throw exception
                }

            return if (response.sdkHttpResponse().isSuccessful) {
                UploadedFileLocator(
                    objectKey = objectKey,
                    eTag = response.eTag().removeSurrounding("\""),
                    versionId = response.versionId(),
                )
            } else {
                null
            }
        }
    }
}
