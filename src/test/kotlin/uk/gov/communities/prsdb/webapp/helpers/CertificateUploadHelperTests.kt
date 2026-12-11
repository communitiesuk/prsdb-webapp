package uk.gov.communities.prsdb.webapp.helpers

import jakarta.servlet.http.HttpServletRequest
import org.apache.commons.fileupload2.core.FileItemInput
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.validation.SimpleErrors
import org.springframework.validation.Validator
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockFileItemInput
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockFileItemInputIterator
import java.nio.file.InvalidPathException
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

    @InjectMocks
    private lateinit var certificateUploadHelper: CertificateUploadHelper

    private val uploadFileName = "test-upload-file"
    private val token = "valid-token"

    private val validFileItemInput = MockFileItemInput(name = "test.png", contentType = "image/png", stream = mock())
    private val noValidationErrors = SimpleErrors(object {})
    private val validationErrors = SimpleErrors(object {}).apply { reject("any-error-code") }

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
}
