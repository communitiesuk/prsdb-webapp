package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService.Companion.FILE_UPLOAD_COOKIE_NAME
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@ExtendWith(MockitoExtension::class)
class FileUploadCookieServiceTests {
    @Mock
    private lateinit var mockTokenCookieService: TokenCookieService

    @Mock
    private lateinit var mockRequest: HttpServletRequest

    @Mock
    private lateinit var mockResponse: HttpServletResponse

    @InjectMocks
    private lateinit var fileUploadCookieService: FileUploadCookieService

    private val requestUri = "/some/path"

    @Nested
    inner class AddFileUploadCookieToResponse {
        @Test
        fun `addFileUploadCookieToResponse creates a cookie, adds it to the response and returns its token`() {
            val cookie = Cookie(FILE_UPLOAD_COOKIE_NAME, "token")
            whenever(mockRequest.requestURI).thenReturn(requestUri)
            whenever(mockTokenCookieService.createCookieForValue(FILE_UPLOAD_COOKIE_NAME, requestUri)).thenReturn(cookie)

            val token = fileUploadCookieService.addFileUploadCookieToResponse()

            verify(mockTokenCookieService).createCookieForValue(FILE_UPLOAD_COOKIE_NAME, requestUri)
            verify(mockResponse).addCookie(cookie)
            assertEquals("token", token)
        }
    }

    @Nested
    inner class ValidateAndUseToken {
        private val token = "valid-token"

        @BeforeEach
        fun setUp() {
            whenever(mockRequest.requestURI).thenReturn(requestUri)
        }

        // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
        @Test
        fun `validateAndUseToken uses the token when it is valid`() {
            whenever(mockTokenCookieService.isTokenForCookieValue(token, requestUri)).thenReturn(true)

            fileUploadCookieService.validateAndUseToken(token)

            verify(mockTokenCookieService).useToken(token)
        }

        // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
        @Test
        fun `validateAndUseToken throws ResponseStatusException when the token is invalid`() {
            whenever(mockTokenCookieService.isTokenForCookieValue(token, requestUri)).thenReturn(false)

            val exception =
                assertThrows<ResponseStatusException> {
                    fileUploadCookieService.validateAndUseToken(token)
                }

            assertEquals(400, exception.statusCode.value())
        }

        @Test
        fun `useTokenIfValid uses the token and returns true when it is valid`() {
            whenever(mockTokenCookieService.isTokenForCookieValue(token, requestUri)).thenReturn(true)

            val wasUsed = fileUploadCookieService.useTokenIfValid(token)

            assertTrue(wasUsed)
            verify(mockTokenCookieService).useToken(token)
        }

        @Test
        fun `useTokenIfValid returns false without using the token when it is invalid`() {
            whenever(mockTokenCookieService.isTokenForCookieValue(token, requestUri)).thenReturn(false)

            val wasUsed = fileUploadCookieService.useTokenIfValid(token)

            assertFalse(wasUsed)
            verify(mockTokenCookieService, never()).useToken(any())
        }
    }
}
