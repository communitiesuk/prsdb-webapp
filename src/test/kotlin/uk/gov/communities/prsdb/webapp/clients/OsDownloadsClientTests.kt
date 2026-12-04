package uk.gov.communities.prsdb.webapp.clients

import com.sun.net.httpserver.HttpServer
import org.apache.http.HttpException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.exceptions.RateLimitExceededException
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockHttpResponse
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.http.HttpClient
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletableFuture.completedFuture
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OsDownloadsClientTests {
    private lateinit var mockHttpClient: HttpClient
    private lateinit var osDownloadsClient: OsDownloadsClient

    @BeforeEach
    fun setup() {
        mockHttpClient = mock()
        osDownloadsClient =
            OsDownloadsClient(mockHttpClient, "http://test/base/url", "test-api-key", Duration.ofSeconds(5), Duration.ofSeconds(10))
    }

    @Test
    fun `osDownloadsClient throws a RateLimitExceededException when the response's status code is 429`() {
        whenever(
            mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()),
        ).thenReturn(completedFuture(MockHttpResponse(429)))

        assertThrows<RateLimitExceededException> { osDownloadsClient.getDataPackageVersionHistory("dataPackageId") }
    }

    @Test
    fun `osDownloadsClient throws a HttpException when the response has a non-429 error status code and is in the expected format`() {
        val errorBody = "{'message':'example error message'}"
        whenever(
            mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()),
        ).thenReturn(completedFuture(MockHttpResponse(400, errorBody)))

        val thrownException = assertThrows<HttpException> { osDownloadsClient.getDataPackageVersionHistory("dataPackageId") }

        val expectedErrorMessage = "Error 400: example error message"
        assertEquals(expectedErrorMessage, thrownException.message)
    }

    @Test
    fun `osDownloadsClient throws a HttpException when the response has a non-429 error status code and is in an unexpected format`() {
        val errorBody = "wrong error format"
        whenever(
            mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()),
        ).thenReturn(completedFuture(MockHttpResponse(400, errorBody)))

        val thrownException = assertThrows<HttpException> { osDownloadsClient.getDataPackageVersionHistory("dataPackageId") }

        val expectedErrorMessage = "Error 400: wrong error format"
        assertEquals(expectedErrorMessage, thrownException.message)
    }

    @Test
    fun `getDataPackageVersionHistory returns the response body as a string when the response's status code is 200`() {
        val responseBody = "body"
        whenever(
            mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()),
        ).thenReturn(completedFuture(MockHttpResponse(body = responseBody)))

        val returnedResponseBody = osDownloadsClient.getDataPackageVersionHistory("dataPackageId")

        assertEquals(responseBody, returnedResponseBody)
    }

    @Test
    fun `getDataPackageVersionDetails returns the response body as a string when the response's status code is 200`() {
        val responseBody = "body"
        whenever(
            mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()),
        ).thenReturn(completedFuture(MockHttpResponse(body = responseBody)))

        val returnedResponseBody = osDownloadsClient.getDataPackageVersionDetails("dataPackageId", "versionId")

        assertEquals(responseBody, returnedResponseBody)
    }

    @Test
    fun `getDataPackageVersionFile throws a HttpException when the response doesn't contain a redirect location`() {
        whenever(
            mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()),
        ).thenReturn(completedFuture(MockHttpResponse(statusCode = 307)))

        val thrownException =
            assertThrows<HttpException> { osDownloadsClient.getDataPackageVersionFile("dataPackageId", "versionId", "fileName") }

        val expectedErrorMessage = "307 response from OS Downloads missing 'location' header"
        assertEquals(expectedErrorMessage, thrownException.message)
    }

    @ParameterizedTest
    @ValueSource(ints = [302, 401])
    fun `getDataPackageVersionFile rejects non-200 file responses`(statusCode: Int) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/file") { exchange ->
            exchange.responseHeaders.add("location", "/other")
            exchange.sendResponseHeaders(statusCode, -1)
            exchange.close()
        }
        server.start()
        try {
            whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()))
                .thenReturn(
                    completedFuture(
                        MockHttpResponse(
                            statusCode = 307,
                            headers = mapOf("location" to listOf("http://127.0.0.1:${server.address.port}/file")),
                        ),
                    ),
                )

            val thrownException =
                assertThrows<HttpException> { osDownloadsClient.getDataPackageVersionFile("dataPackageId", "versionId", "fileName") }

            assertEquals("Error $statusCode: Unable to download file from OS Downloads", thrownException.message)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `getDataPackageVersionFile returns the response body as an input stream when the response's status code is 200`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/file") { exchange ->
            val body = "body".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()))
                .thenReturn(
                    completedFuture(
                        MockHttpResponse(
                            statusCode = 307,
                            headers = mapOf("location" to listOf("http://127.0.0.1:${server.address.port}/file")),
                        ),
                    ),
                )

            val returnedResponseBody =
                osDownloadsClient.getDataPackageVersionFile("dataPackageId", "versionId", "fileName").use { String(it.readAllBytes()) }
            assertEquals("body", returnedResponseBody)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `osDownloadsClient stops waiting for OS Downloads to respond after the read timeout`() {
        ServerSocket(0).use { unresponsiveServer ->
            val client =
                OsDownloadsClient(
                    HttpClient.newHttpClient(),
                    "http://127.0.0.1:${unresponsiveServer.localPort}",
                    "test-api-key",
                    Duration.ofSeconds(1),
                    Duration.ofMillis(100),
                )

            assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                assertThrows<HttpTimeoutException> { client.getDataPackageVersionHistory("dataPackageId") }
            }
        }
    }

    @Test
    fun `osDownloadsClient cancels the request when the waiting thread is interrupted`() {
        val responseFuture = CompletableFuture<HttpResponse<String>>()
        whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>())).thenReturn(responseFuture)

        try {
            Thread.currentThread().interrupt()
            assertThrows<InterruptedException> { osDownloadsClient.getDataPackageVersionHistory("dataPackageId") }
            assertTrue(responseFuture.isCancelled)
        } finally {
            Thread.interrupted()
        }
    }

    @Test
    fun `osDownloadsClient stops waiting for a response body that stalls after the headers are sent`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.flush()
            Thread.sleep(2000)
            exchange.close()
        }
        server.start()

        try {
            val client =
                OsDownloadsClient(
                    HttpClient.newHttpClient(),
                    "http://127.0.0.1:${server.address.port}",
                    "test-api-key",
                    Duration.ofSeconds(1),
                    Duration.ofMillis(100),
                )

            assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                assertThrows<HttpTimeoutException> { client.getDataPackageVersionHistory("dataPackageId") }
            }
        } finally {
            server.stop(0)
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `file download times out when the response body stalls`(sendInitialBytes: Boolean) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/dataPackages") { exchange ->
            exchange.responseHeaders.add("location", "http://127.0.0.1:${server.address.port}/file")
            exchange.sendResponseHeaders(307, -1)
            exchange.close()
        }
        server.createContext("/file") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            if (sendInitialBytes) exchange.responseBody.write("partial".toByteArray())
            exchange.responseBody.flush()
            Thread.sleep(800)
            exchange.close()
        }
        server.start()

        try {
            val client =
                OsDownloadsClient(
                    HttpClient.newHttpClient(),
                    "http://127.0.0.1:${server.address.port}",
                    "test-api-key",
                    Duration.ofSeconds(1),
                    Duration.ofMillis(200),
                )

            assertTimeoutPreemptively(Duration.ofSeconds(3)) {
                assertThrows<SocketTimeoutException> {
                    client.getDataPackageVersionFile("dataPackageId", "versionId", "fileName").use { it.readAllBytes() }
                }
            }
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `file download times out waiting for response headers`() {
        ServerSocket(0).use { unresponsiveServer ->
            whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()))
                .thenReturn(
                    completedFuture(
                        MockHttpResponse(
                            statusCode = 307,
                            headers = mapOf("location" to listOf("http://127.0.0.1:${unresponsiveServer.localPort}/file")),
                        ),
                    ),
                )
            val client =
                OsDownloadsClient(mockHttpClient, "http://test", "test-api-key", Duration.ofSeconds(1), Duration.ofMillis(200))

            assertTimeoutPreemptively(Duration.ofSeconds(3)) {
                assertThrows<SocketTimeoutException> { client.getDataPackageVersionFile("dataPackageId", "versionId", "fileName") }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(longs = [0, 2147483648])
    fun `file download rejects unsupported timeout values`(timeoutMillis: Long) {
        whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<String>>()))
            .thenReturn(completedFuture(MockHttpResponse(statusCode = 307, headers = mapOf("location" to listOf("http://127.0.0.1/file")))))
        val client =
            OsDownloadsClient(mockHttpClient, "http://test", "test-api-key", Duration.ofSeconds(1), Duration.ofMillis(timeoutMillis))

        assertThrows<IllegalArgumentException> { client.getDataPackageVersionFile("dataPackageId", "versionId", "fileName") }
    }

    @Test
    fun `file download can take longer than the read timeout when data continues to arrive`() {
        val chunks = listOf("file", " ", "contents", " ", "arrive")
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/dataPackages") { exchange ->
            exchange.responseHeaders.add("location", "http://127.0.0.1:${server.address.port}/file")
            exchange.sendResponseHeaders(307, -1)
            exchange.close()
        }
        server.createContext("/file") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { body ->
                chunks.forEach { chunk ->
                    body.write(chunk.toByteArray())
                    body.flush()
                    Thread.sleep(150)
                }
            }
        }
        server.start()

        try {
            val client =
                OsDownloadsClient(
                    HttpClient.newHttpClient(),
                    "http://127.0.0.1:${server.address.port}",
                    "test-api-key",
                    Duration.ofSeconds(1),
                    Duration.ofMillis(500),
                )

            val downloadedContents =
                client.getDataPackageVersionFile("dataPackageId", "versionId", "fileName").use { String(it.readAllBytes()) }

            assertEquals(chunks.joinToString(""), downloadedContents)
        } finally {
            server.stop(0)
        }
    }
}
