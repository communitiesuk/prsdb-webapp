package uk.gov.communities.prsdb.webapp.local.api.controllers

import com.github.dockerjava.zerodep.shaded.org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder
import com.github.dockerjava.zerodep.shaded.org.apache.hc.core5.http.ContentType
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import uk.gov.communities.prsdb.webapp.local.services.LocalFileUploader
import uk.gov.communities.prsdb.webapp.local.services.LocalVirusScanSimulator
import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import java.io.File
import java.util.UUID

class MockS3ControllerTests {
    private val localFileUploader: LocalFileUploader = mock()
    private val localVirusScanSimulator: LocalVirusScanSimulator = mock()
    private val mvc = MockMvcBuilders.standaloneSetup(MockS3Controller(localFileUploader, localVirusScanSimulator)).build()
    private val keyPrefix = "mock-s3-controller-tests-${UUID.randomUUID()}"

    @AfterEach
    fun deleteStoredFiles() {
        File(".local-uploads/$keyPrefix").deleteRecursively()
    }

    @Test
    fun `postObject stores the file under the key with its file name, simulates its scan and redirects to the success URL with the key`() {
        // Arrange
        val key = "$keyPrefix/my_cert.pdf"
        val locator = UploadedFileLocator(key, "etag", "version")
        whenever(localFileUploader.getUploadedFileOrNull(key)).thenReturn(locator)
        val entity =
            MultipartEntityBuilder
                .create()
                .addTextBody("key", "$keyPrefix/\${filename}")
                .addTextBody("success_action_redirect", "http://localhost/done?journeyId=1")
                .addBinaryBody("file", "file contents".toByteArray(), ContentType.APPLICATION_OCTET_STREAM, "my:cert.pdf")
                .build()

        // Act, Assert
        mvc
            .post("/local/s3/bucket") {
                contentType = MediaType.parseMediaType(entity.contentType)
                content = entity.content.readAllBytes()
            }.andExpect {
                status { isSeeOther() }
                header { string("Location", "http://localhost/done?journeyId=1&key=$key") }
            }
        assertEquals("file contents", File(".local-uploads/$key").readText())
        verify(localVirusScanSimulator).simulateScan(locator, "my:cert.pdf")
    }
}
