package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpSession
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import uk.gov.communities.prsdb.webapp.constants.BACK_URL_STORAGE_SESSION_ATTRIBUTE
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService.Companion.MAX_STORED_BACK_URLS
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@ExtendWith(MockitoExtension::class)
class BackUrlStorageServiceTests {
    @Mock
    private lateinit var httpSession: HttpSession

    @Mock
    private lateinit var request: HttpServletRequest

    @InjectMocks
    private lateinit var backUrlStorageService: BackUrlStorageService

    private val requestUri = "/test"
    private val queryString = "param=value"
    private val exampleUrl = "$requestUri?$queryString"

    @BeforeEach
    fun setUp() {
        val servletRequestAttributes = ServletRequestAttributes(request)
        RequestContextHolder.setRequestAttributes(servletRequestAttributes)
    }

    @Nested
    inner class StoreCurrentUrlReturningKeyTests {
        @BeforeEach
        fun setUp() {
            whenever(request.requestURI).thenReturn(requestUri)
            whenever(request.queryString).thenReturn(queryString)
        }

        @Test
        fun `If available as a key, storeCurrentUrlReturningKey saves the current URL in the session by hashCode`() {
            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession).setAttribute(
                eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE),
                urlMapCaptor.capture(),
            )

            val url = urlMapCaptor.firstValue[urlKey]

            assertEquals(abs(url.hashCode()), urlKey)
        }

        @Test
        fun `If current URL is already saved by its hashCode, storeCurrentUrlReturningKey returns the current URLs key`() {
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE))
                .thenReturn(mapOf(abs(exampleUrl.hashCode()) to exampleUrl))

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession, never()).setAttribute(anyOrNull(), anyOrNull())

            assertEquals(abs(exampleUrl.hashCode()), urlKey)
        }

        @Suppress("ktlint:standard:max-line-length")
        @Test
        fun `If another URL is already saved by the same hashCode, storeCurrentUrlReturningKey saves the current URL in the session with a different key`() {
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE))
                .thenReturn(mapOf(abs(exampleUrl.hashCode()) to "another url"))

            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession).setAttribute(
                eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE),
                urlMapCaptor.capture(),
            )

            val url = urlMapCaptor.firstValue[urlKey]

            assertEquals(exampleUrl, url)
            assertNotEquals(urlKey, exampleUrl.hashCode())
        }

        @Suppress("ktlint:standard:max-line-length")
        @Test
        fun `If another URL is already saved by the same hashCode and the current URL has already been saved, storeCurrentUrlReturningKey returns the current URLs key`() {
            val usedKey = 12345
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE))
                .thenReturn(mapOf(abs(exampleUrl.hashCode()) to "another url", usedKey to exampleUrl))

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession, never()).setAttribute(anyOrNull(), anyOrNull())

            assertEquals(usedKey, urlKey)
        }

        @Test
        fun `storeCurrentUrlReturningKey with fragment appends the fragment to the stored URL`() {
            val fragment = "my-section"
            val expectedUrl = "$exampleUrl#$fragment"
            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey(fragment)
            verify(httpSession).setAttribute(
                eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE),
                urlMapCaptor.capture(),
            )

            val storedUrl = urlMapCaptor.firstValue[urlKey]
            assertEquals(expectedUrl, storedUrl)
        }

        @Test
        fun `storeCurrentUrlReturningKey with null fragment stores the URL without a fragment`() {
            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey(null)
            verify(httpSession).setAttribute(
                eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE),
                urlMapCaptor.capture(),
            )

            val storedUrl = urlMapCaptor.firstValue[urlKey]
            assertEquals(exampleUrl, storedUrl)
        }

        @Test
        fun `storeCurrentUrlReturningKey evicts the oldest stored URL when storing a new URL would exceed the limit`() {
            val fullMap = backUrlMapWithKeys(1..MAX_STORED_BACK_URLS)
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE)).thenReturn(fullMap)
            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession).setAttribute(eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE), urlMapCaptor.capture())

            val storedMap = urlMapCaptor.firstValue
            assertEquals(MAX_STORED_BACK_URLS, storedMap.size)
            assertFalse(storedMap.containsKey(1))
            assertTrue(storedMap.containsKey(2))
            assertEquals(exampleUrl, storedMap[urlKey])
        }

        @Suppress("ktlint:standard:max-line-length")
        @Test
        fun `storeCurrentUrlReturningKey evicts the oldest stored URL when storing a URL with a hash collision would exceed the limit`() {
            val collidingKey = abs(exampleUrl.hashCode())
            val fullMap = backUrlMapWithKeys(1 until MAX_STORED_BACK_URLS) + (collidingKey to "another url")
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE)).thenReturn(fullMap)
            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession).setAttribute(eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE), urlMapCaptor.capture())

            val storedMap = urlMapCaptor.firstValue
            assertEquals(MAX_STORED_BACK_URLS, storedMap.size)
            assertFalse(storedMap.containsKey(1))
            assertEquals("another url", storedMap[collidingKey])
            assertEquals(exampleUrl, storedMap[urlKey])
        }

        @Suppress("ktlint:standard:max-line-length")
        @Test
        fun `storeCurrentUrlReturningKey does not update the session when the URL is already stored and the limit is reached`() {
            val fullMap = backUrlMapWithKeys(1 until MAX_STORED_BACK_URLS) + (abs(exampleUrl.hashCode()) to exampleUrl)
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE)).thenReturn(fullMap)

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()

            verify(httpSession, never()).setAttribute(anyOrNull(), anyOrNull())
            assertEquals(abs(exampleUrl.hashCode()), urlKey)
        }

        @Test
        fun `storeCurrentUrlReturningKey trims a map that is already over the limit to the newest URLs`() {
            val overfullMap = backUrlMapWithKeys(1..MAX_STORED_BACK_URLS + 10)
            whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE)).thenReturn(overfullMap)
            val urlMapCaptor = argumentCaptor<Map<Int, String>>()

            val urlKey = backUrlStorageService.storeCurrentUrlReturningKey()
            verify(httpSession).setAttribute(eq(BACK_URL_STORAGE_SESSION_ATTRIBUTE), urlMapCaptor.capture())

            val storedMap = urlMapCaptor.firstValue
            assertEquals(MAX_STORED_BACK_URLS, storedMap.size)
            assertFalse(storedMap.containsKey(11))
            assertTrue(storedMap.containsKey(12))
            assertEquals(exampleUrl, storedMap[urlKey])
        }
    }

    @Test
    fun `getBackUrl returns the corresponding url in storage`() {
        val expectedUrl = "a url"
        val key = 277
        whenever(httpSession.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE))
            .thenReturn(mapOf(key to expectedUrl))

        val url = backUrlStorageService.getBackUrl(key)

        assertEquals(expectedUrl, url)
    }

    private fun backUrlMapWithKeys(keys: IntRange): Map<Int, String> = keys.associateWith { "/url-$it" }
}
