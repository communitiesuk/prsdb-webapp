package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import software.amazon.awssdk.http.SdkHttpResponse
import software.amazon.awssdk.services.s3.model.CopyObjectRequest
import software.amazon.awssdk.services.s3.model.CopyObjectResponse
import software.amazon.awssdk.services.s3.model.CopyObjectResult
import software.amazon.awssdk.transfer.s3.S3TransferManager
import software.amazon.awssdk.transfer.s3.model.CompletedCopy
import software.amazon.awssdk.transfer.s3.model.Copy
import software.amazon.awssdk.transfer.s3.model.CopyRequest
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import java.util.concurrent.CompletableFuture
import java.util.function.Consumer

class AwsS3DequarantiningFileCopierTests {
    private lateinit var transferManager: S3TransferManager
    private lateinit var copier: AwsS3DequarantiningFileCopier

    @BeforeEach
    fun setUp() {
        transferManager = mock()
        copier = AwsS3DequarantiningFileCopier(transferManager, "quarantine-bucket", "safe-bucket")

        val response =
            CopyObjectResponse
                .builder()
                .copyObjectResult(CopyObjectResult.builder().eTag("safe-etag").build())
                .versionId("safe-version")
                .sdkHttpResponse(SdkHttpResponse.builder().statusCode(200).build())
                .build() as CopyObjectResponse
        val copy = mock<Copy>()
        whenever(copy.completionFuture())
            .thenReturn(CompletableFuture.completedFuture(CompletedCopy.builder().response(response).build()))
        whenever(transferManager.copy(any<Consumer<CopyRequest.Builder>>())).thenReturn(copy)
    }

    @Test
    fun `copyFile copies the stored version of the quarantined object`() {
        copier.copyFile(fileUpload(versionId = "quarantine-version"))

        val copyObjectRequest = capturedCopyObjectRequest()
        assertEquals("quarantine-bucket", copyObjectRequest.sourceBucket())
        assertEquals("object-key", copyObjectRequest.sourceKey())
        assertEquals("quarantine-version", copyObjectRequest.sourceVersionId())
        assertEquals("safe-bucket", copyObjectRequest.destinationBucket())
        assertEquals("object-key", copyObjectRequest.destinationKey())
    }

    @Test
    fun `copyFile copies the current version when no version is stored`() {
        copier.copyFile(fileUpload(versionId = null))

        assertNull(capturedCopyObjectRequest().sourceVersionId())
    }

    private fun capturedCopyObjectRequest(): CopyObjectRequest {
        val captor = argumentCaptor<Consumer<CopyRequest.Builder>>()
        verify(transferManager).copy(captor.capture())
        val builder = CopyRequest.builder()
        captor.firstValue.accept(builder)
        return builder.build().copyObjectRequest()
    }

    private fun fileUpload(versionId: String?) = FileUpload(FileUploadStatus.QUARANTINED, "object-key", "pdf", "quarantine-etag", versionId)
}
