package uk.gov.communities.prsdb.webapp.services

import org.springframework.beans.factory.annotation.Value
import software.amazon.awssdk.core.async.BlockingInputStreamAsyncRequestBody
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
    @Value("\${aws.s3.quarantineBucket}")
    private val bucketName: String,
    private val subscribeTimeout: Duration = Duration.ofSeconds(10),
    private val completionTimeout: Duration = Duration.ofSeconds(60),
) : FileUploader {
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
