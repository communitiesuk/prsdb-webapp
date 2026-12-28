package uk.gov.communities.prsdb.webapp.helpers

import jakarta.servlet.http.HttpServletRequest
import org.apache.commons.fileupload2.core.FileItemInput
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.validation.SimpleErrors
import org.springframework.validation.Validator
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.models.viewModels.UploadFormViewModel
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.S3PostPolicySigner
import uk.gov.communities.prsdb.webapp.services.UploadService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockFileItemInput
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockFileItemInputIterator
import java.nio.file.InvalidPathException
import java.time.Duration
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class CertificateUploadHelperTests {
    @Mock
    private lateinit var mockFileUploadCookieService: FileUploadCookieService

    @Mock
    private lateinit var mockUploadService: UploadService

    @Mock
    private lateinit var mockValidator: Validator

    @Mock
    private lateinit var mockRequest: HttpServletRequest

    @Mock
    private lateinit var mockUploadedFileIdService: UploadedFileIdService

    @Mock
    private lateinit var mockS3PostPolicySigner: S3PostPolicySigner

    private lateinit var certificateUploadHelper: CertificateUploadHelper

    private val uploadFileName = "test-upload-file"
    private val token = "valid-token"

    private val validFileItemInput = MockFileItemInput(name = "test.png", contentType = "image/png", stream = mock())
    private val noValidationErrors = SimpleErrors(object {})
    private val validationErrors = SimpleErrors(object {}).apply { reject("any-error-code") }

    @BeforeEach
    fun setUp() {
        val currentRequest =
            MockHttpServletRequest("GET", "/landlord/register-property/gas-safety-certificate-file-upload").apply {
                scheme = "https"
                serverName = "example.test"
                serverPort = 443
                queryString = "journeyId=abc&key=old-key&bucket=old-bucket&etag=old-etag"
            }
        certificateUploadHelper =
            CertificateUploadHelper(
                mockFileUploadCookieService,
                mockUploadService,
                mockValidator,
                mockUploadedFileIdService,
                mockS3PostPolicySigner,
                currentRequest,
                "quarantine-bucket",
                "https://quarantine-bucket.s3.eu-west-2.amazonaws.com",
                Duration.ofHours(1),
            )
    }

    // TODO PDJB-2537: Remove these tests when the PRESIGNED_POST_UPLOADS flag is removed
    @Nested
    inner class UploadFileAndReturnFormModel {
        @Test
        fun `validates and uses the token`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockFileUploadCookieService).validateAndUseToken(token)
        }

        @Test
        fun `throws ResponseStatusException when token validation fails`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockFileUploadCookieService.validateAndUseToken(token))
                .thenThrow(ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid upload token"))

            assertThrows<ResponseStatusException> {
                certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)
            }
        }

        @Test
        fun `throws ResponseStatusException when no file is present in the request`() {
            val emptyIterator = MockFileItemInputIterator(emptyList())

            val exception =
                assertThrows<ResponseStatusException> {
                    certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, emptyIterator, token, mockRequest)
                }

            assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        }

        @Test
        fun `throws ResponseStatusException and does not upload when the file name is longer than the maximum length`() {
            val longFileName = "a".repeat(CertificateUploadHelper.MAX_FILE_NAME_LENGTH - 3) + ".png"
            val fileItemInput = MockFileItemInput(name = longFileName, contentType = "image/png", stream = mock())
            val fileInputIterator = MockFileItemInputIterator(listOf(fileItemInput))

            val exception =
                assertThrows<ResponseStatusException> {
                    certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)
                }

            assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
            verify(mockUploadService, never()).uploadFile(any(), any(), any(), any())
        }

        @Test
        fun `throws ResponseStatusException and does not upload when the file name is invalid`() {
            // Arrange
            val fileItemInput = mock(FileItemInput::class.java)
            whenever(fileItemInput.name).thenThrow(InvalidPathException("bad\u0000name.png", "Invalid file name"))
            val fileInputIterator = MockFileItemInputIterator(listOf(fileItemInput))

            // Act
            val exception =
                assertThrows<ResponseStatusException> {
                    certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)
                }

            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
            verify(mockUploadService, never()).uploadFile(any(), any(), any(), any())
        }

        @Test
        fun `uploads the file when the file name is exactly the maximum length`() {
            val maxLengthFileName = "a".repeat(CertificateUploadHelper.MAX_FILE_NAME_LENGTH - 4) + ".png"
            val fileItemInput = MockFileItemInput(name = maxLengthFileName, contentType = "image/png", stream = mock())
            val fileInputIterator = MockFileItemInputIterator(listOf(fileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockUploadService.uploadFile(any(), any(), any(), any())).thenReturn(FileUpload())

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockUploadService).uploadFile(any(), any(), any(), any())
        }

        @Test
        fun `uploads the file when validation passes`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockUploadService.uploadFile(any(), any(), any(), any())).thenReturn(FileUpload())

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockUploadService).uploadFile(any(), any(), any(), any())
        }

        @Test
        fun `does not upload the file when validation fails`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(validationErrors)

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockUploadService, never()).uploadFile(any(), any(), any(), any())
        }

        @Test
        fun `returns only the uploaded file's metadata as form data`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockUploadService.uploadFile(any(), any(), any(), any())).thenReturn(FileUpload())

            val formData =
                certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            assertEquals(
                mapOf("certificate" to null, "name" to "test.png", "contentType" to "image/png", "contentLength" to 100L),
                formData,
            )
        }

        @Test
        fun `records the id of the uploaded file for the current request`() {
            val fileUpload = FileUpload()
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockUploadService.uploadFile(any(), any(), any(), any())).thenReturn(fileUpload)

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockUploadedFileIdService).recordUploadedFileId(fileUpload.id)
        }

        @Test
        fun `records no uploaded file for the current request when upload returns null`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockUploadService.uploadFile(any(), any(), any(), any())).thenReturn(null)

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockUploadedFileIdService).recordUploadedFileId(null)
        }

        @Test
        fun `records no uploaded file for the current request when validation fails`() {
            val fileInputIterator = MockFileItemInputIterator(listOf(validFileItemInput))
            whenever(mockRequest.contentLengthLong).thenReturn(100L)
            whenever(mockValidator.validateObject(any())).thenReturn(validationErrors)

            certificateUploadHelper.uploadFileAndReturnFormModel(uploadFileName, fileInputIterator, token, mockRequest)

            verify(mockUploadedFileIdService).recordUploadedFileId(null)
        }
    }

    @Nested
    inner class CreateUploadForm {
        @Test
        fun `signs a policy for the step's key prefix that redirects back to the step without any earlier S3 parameters`() {
            // Arrange
            val fields = mapOf("key" to "certificateUpload.gas-safety-certificate-file-upload.$token/\${filename}")
            whenever(mockFileUploadCookieService.addFileUploadCookieToResponse()).thenReturn(token)
            whenever(
                mockS3PostPolicySigner.createFormFields(
                    "quarantine-bucket",
                    "certificateUpload.gas-safety-certificate-file-upload.$token/",
                    15728640L,
                    "https://example.test/landlord/register-property/gas-safety-certificate-file-upload?journeyId=abc",
                    Duration.ofHours(1),
                ),
            ).thenReturn(fields)

            // Act
            val form = certificateUploadHelper.createUploadForm("gas-safety-certificate-file-upload")

            // Assert
            assertEquals(UploadFormViewModel("https://quarantine-bucket.s3.eu-west-2.amazonaws.com", fields), form)
        }
    }

    @Nested
    inner class CompleteUpload {
        private val stepName = "gas-safety-certificate-file-upload"
        private val objectKey = "certificateUpload.$stepName.$token/cert.pdf"

        @Test
        fun `saves the upload and records its id when the file is valid and its key was issued for the upload token`() {
            // Arrange
            val fileUpload = FileUpload()
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockFileUploadCookieService.getTokenFromRequestOrNull()).thenReturn(token)
            whenever(mockFileUploadCookieService.useTokenIfValid(token)).thenReturn(true)
            whenever(mockUploadService.saveUploadedFileOrNull(objectKey, "pdf", "cert.pdf")).thenReturn(fileUpload)

            // Act
            val formData = certificateUploadHelper.completeUpload(objectKey, stepName)

            // Assert
            verify(mockUploadedFileIdService).recordUploadedFileId(fileUpload.id)
            assertEquals("cert.pdf", formData["name"])
            assertEquals("application/pdf", formData["contentType"])
        }

        @Test
        fun `records no upload and leaves the token alone when the key was not issued for the upload token`() {
            // Arrange
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockFileUploadCookieService.getTokenFromRequestOrNull()).thenReturn("other-token")

            // Act
            certificateUploadHelper.completeUpload(objectKey, stepName)

            // Assert
            verify(mockFileUploadCookieService, never()).useTokenIfValid(any())
            verify(mockUploadedFileIdService).recordUploadedFileId(null)
            verifyNoInteractions(mockUploadService)
        }

        @Test
        fun `records no upload when the upload token is not valid`() {
            // Arrange
            whenever(mockValidator.validateObject(any())).thenReturn(noValidationErrors)
            whenever(mockFileUploadCookieService.getTokenFromRequestOrNull()).thenReturn(token)
            whenever(mockFileUploadCookieService.useTokenIfValid(token)).thenReturn(false)

            // Act
            certificateUploadHelper.completeUpload(objectKey, stepName)

            // Assert
            verify(mockUploadedFileIdService).recordUploadedFileId(null)
            verifyNoInteractions(mockUploadService)
        }

        @Test
        fun `records no upload when the file is invalid`() {
            // Arrange
            whenever(mockValidator.validateObject(any())).thenReturn(validationErrors)

            // Act
            certificateUploadHelper.completeUpload(objectKey, stepName)

            // Assert
            verify(mockUploadedFileIdService).recordUploadedFileId(null)
            verifyNoInteractions(mockUploadService)
        }

        @Test
        fun `throws when the file name is longer than the maximum length`() {
            // Arrange
            val longKey = "certificateUpload.$stepName.$token/" + "a".repeat(CertificateUploadHelper.MAX_FILE_NAME_LENGTH - 3) + ".pdf"

            // Act
            val exception = assertThrows<ResponseStatusException> { certificateUploadHelper.completeUpload(longKey, stepName) }

            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
            verifyNoInteractions(mockUploadService)
        }
    }
}
