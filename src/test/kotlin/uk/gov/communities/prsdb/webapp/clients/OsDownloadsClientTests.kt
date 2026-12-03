package uk.gov.communities.prsdb.webapp.clients

import com.sun.net.httpserver.HttpServer
import org.apache.http.HttpException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.exceptions.RateLimitExceededException
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockHttpResponse
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.http.HttpClient
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.util.concurrent.CompletableFuture.completedFuture
import kotlin.test.assertEquals

class OsDownloadsClientTests {
    private lateinit var mockHttpClient: HttpClient
    private lateinit var osDownloadsClient: OsDownloadsClient

    @BeforeEach
    fun setup() {
        mockHttpClient = mock()
        osDownloadsClient = OsDownloadsClient(mockHttpClient, "http://test/base/url", "test-api-key", Duration.ofSeconds(10))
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

    @Test
    fun `getDataPackageVersionFile throws a HttpException when the redirect's response's status code isn't 200`() {
        whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<Any>>()))
            .thenReturn(completedFuture(MockHttpResponse(statusCode = 307, headers = mapOf("location" to listOf("http://redirect.uri")))))
            .thenReturn(completedFuture(MockHttpResponse(401)))

        val thrownException =
            assertThrows<HttpException> { osDownloadsClient.getDataPackageVersionFile("dataPackageId", "versionId", "fileName") }

        val expectedErrorMessage = "Error 401: Unable to download file from OS Downloads"
        assertEquals(expectedErrorMessage, thrownException.message)
    }

    @Test
    fun `getDataPackageVersionFile returns the response body as an input stream when the response's status code is 200`() {
        val responseBody = "body".byteInputStream()
        whenever(mockHttpClient.sendAsync(any(), any<HttpResponse.BodyHandler<Any>>()))
            .thenReturn(completedFuture(MockHttpResponse(statusCode = 307, headers = mapOf("location" to listOf("http://redirect.uri")))))
            .thenReturn(completedFuture(MockHttpResponse(body = responseBody)))

        val returnedResponseBody = osDownloadsClient.getDataPackageVersionFile("dataPackageId", "versionId", "fileName")
        assertEquals(responseBody, returnedResponseBody)
    }

    @Test
    fun `osDownloadsClient stops waiting for OS Downloads to respond after the read timeout`() {
        ServerSocket(0).use { unresponsiveServer ->
            val client =
                OsDownloadsClient(
                    HttpClient.newHttpClient(),
                    "http://127.0.0.1:${unresponsiveServer.localPort}",
                    "test-api-key",
                    Duration.ofMillis(100),
                )

            assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                assertThrows<HttpTimeoutException> { client.getDataPackageVersionHistory("dataPackageId") }
            }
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
                    Duration.ofMillis(100),
                )

            assertTimeoutPreemptively(Duration.ofSeconds(1)) {
                assertThrows<HttpTimeoutException> { client.getDataPackageVersionHistory("dataPackageId") }
            }
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `osDownloadsClient does not apply the read timeout to streaming a file download`() {
        val fileContents = "file contents"
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/dataPackages") { exchange ->
            exchange.responseHeaders.add("location", "http://127.0.0.1:${server.address.port}/file")
            exchange.sendResponseHeaders(307, -1)
            exchange.close()
        }
        server.createContext("/file") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.flush()
            Thread.sleep(500)
            exchange.responseBody.use { it.write(fileContents.toByteArray()) }
        }
        server.start()

        try {
            val client =
                OsDownloadsClient(
                    HttpClient.newHttpClient(),
                    "http://127.0.0.1:${server.address.port}",
                    "test-api-key",
                    Duration.ofMillis(100),
                )

            val downloadedContents =
                client.getDataPackageVersionFile("dataPackageId", "versionId", "fileName").use { String(it.readAllBytes()) }

            assertEquals(fileContents, downloadedContents)
        } finally {
            server.stop(0)
        }
    }
}
