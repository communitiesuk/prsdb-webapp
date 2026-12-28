package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import software.amazon.awssdk.core.async.BlockingInputStreamAsyncRequestBody
import software.amazon.awssdk.http.SdkHttpResponse
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.HeadObjectRequest
import software.amazon.awssdk.services.s3.model.HeadObjectResponse
import software.amazon.awssdk.services.s3.model.PutObjectResponse
import software.amazon.awssdk.services.s3.model.S3Exception
import software.amazon.awssdk.transfer.s3.S3TransferManager
import software.amazon.awssdk.transfer.s3.model.CompletedUpload
import software.amazon.awssdk.transfer.s3.model.Upload
import software.amazon.awssdk.transfer.s3.model.UploadRequest
import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import java.io.IOException
import java.io.InputStream
import java.io.UncheckedIOException
import java.nio.ByteBuffer
import java.time.Duration
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.TimeoutException
import java.util.function.Consumer

class AwsS3FileUploaderTests {
    private lateinit var transferManager: S3TransferManager
    private val s3Client: S3Client = mock()
    private lateinit var upload: Upload
    private lateinit var completionFuture: CompletableFuture<CompletedUpload>
    private lateinit var requestBody: BlockingInputStreamAsyncRequestBody
    private lateinit var crtSubscriber: RecordingSubscriber

    @BeforeEach
    fun setUp() {
        transferManager = mock()
        upload = mock()
        completionFuture = CompletableFuture()
        crtSubscriber = RecordingSubscriber()
        whenever(upload.completionFuture()).thenReturn(completionFuture)
    }

    // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
    @Test
    fun `uploadFile returns the uploaded object's location without cancelling the upload`() {
        // Arrange
        stubUpload(subscribeImmediately = true)
        completionFuture.complete(completedUpload())
        val uploader = AwsS3FileUploader(transferManager, s3Client, "quarantine-bucket")

        // Act
        val locator = uploader.uploadFile("object-key", "file contents".byteInputStream(), "file.pdf")

        // Assert
        assertEquals(UploadedFileLocator("object-key", "etag", "version"), locator)
        assertTrue(crtSubscriber.completed.isDone)
        assertFalse(completionFuture.isCancelled)
    }

    // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
    @Test
    fun `uploadFile cancels the request body and upload when the S3 client does not start reading in time`() {
        // Arrange
        stubUpload(subscribeImmediately = false)
        val uploader = AwsS3FileUploader(transferManager, s3Client, "quarantine-bucket", subscribeTimeout = Duration.ofSeconds(1))

        // Act
        assertThrows<IllegalStateException> {
            uploader.uploadFile("object-key", "file contents".byteInputStream(), "file.pdf")
        }
        requestBody.subscribe(crtSubscriber)

        // Assert
        assertTrue(completionFuture.isCancelled)
        assertInstanceOf(CancellationException::class.java, crtSubscriber.error.getNow(null))
    }

    // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
    @Test
    fun `uploadFile cancels the upload when reading the uploaded file fails`() {
        // Arrange
        stubUpload(subscribeImmediately = true)
        val failingStream =
            object : InputStream() {
                override fun read(): Int = throw IOException("Client aborted")
            }
        val uploader = AwsS3FileUploader(transferManager, s3Client, "quarantine-bucket")

        // Act
        val thrown = assertThrows<UncheckedIOException> { uploader.uploadFile("object-key", failingStream, "file.pdf") }

        // Assert
        assertInstanceOf(IOException::class.java, thrown.cause)
        assertTrue(completionFuture.isCancelled)
        assertInstanceOf(IOException::class.java, crtSubscriber.error.getNow(null))
    }

    // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
    @Test
    @Timeout(5)
    fun `uploadFile cancels the upload when S3 does not finish in time`() {
        // Arrange
        stubUpload(subscribeImmediately = true)
        val uploader = AwsS3FileUploader(transferManager, s3Client, "quarantine-bucket", completionTimeout = Duration.ofMillis(100))

        // Act
        val thrown =
            assertThrows<CompletionException> {
                uploader.uploadFile("object-key", "file contents".byteInputStream(), "file.pdf")
            }

        // Assert
        assertInstanceOf(TimeoutException::class.java, thrown.cause)
        assertTrue(completionFuture.isCompletedExceptionally)
    }

    @Test
    fun `getUploadedFileOrNull returns the uploaded object's location without quotes around the ETag`() {
        // Arrange
        whenever(s3Client.headObject(any<HeadObjectRequest>()))
            .thenReturn(HeadObjectResponse.builder().eTag("\"etag\"").versionId("version").build())
        val uploader = AwsS3FileUploader(transferManager, s3Client, "quarantine-bucket")

        // Act
        val locator = uploader.getUploadedFileOrNull("object-key")

        // Assert
        assertEquals(UploadedFileLocator("object-key", "etag", "version"), locator)
        val requestCaptor = argumentCaptor<HeadObjectRequest>()
        verify(s3Client).headObject(requestCaptor.capture())
        assertEquals("quarantine-bucket", requestCaptor.firstValue.bucket())
        assertEquals("object-key", requestCaptor.firstValue.key())
    }

    @Test
    fun `getUploadedFileOrNull returns null when there is no object for the key`() {
        // Arrange
        whenever(s3Client.headObject(any<HeadObjectRequest>())).thenThrow(S3Exception.builder().statusCode(404).build())
        val uploader = AwsS3FileUploader(transferManager, s3Client, "quarantine-bucket")

        // Act, Assert
        assertNull(uploader.getUploadedFileOrNull("object-key"))
    }

    private fun stubUpload(subscribeImmediately: Boolean) {
        whenever(transferManager.upload(any<Consumer<UploadRequest.Builder>>())).thenAnswer { invocation ->
            val builder = UploadRequest.builder()
            invocation.getArgument<Consumer<UploadRequest.Builder>>(0).accept(builder)
            requestBody = builder.build().requestBody() as BlockingInputStreamAsyncRequestBody
            if (subscribeImmediately) {
                requestBody.subscribe(crtSubscriber)
            }
            upload
        }
    }

    private fun completedUpload(): CompletedUpload {
        val response =
            PutObjectResponse
                .builder()
                .eTag("\"etag\"")
                .versionId("version")
                .sdkHttpResponse(SdkHttpResponse.builder().statusCode(200).build())
                .build() as PutObjectResponse
        return CompletedUpload.builder().response(response).build()
    }

    private class RecordingSubscriber : Subscriber<ByteBuffer> {
        val completed = CompletableFuture<Unit>()
        val error = CompletableFuture<Throwable>()

        override fun onSubscribe(subscription: Subscription) = subscription.request(Long.MAX_VALUE)

        override fun onNext(item: ByteBuffer) = Unit

        override fun onComplete() {
            completed.complete(Unit)
        }

        override fun onError(throwable: Throwable) {
            error.complete(throwable)
        }
    }
}
