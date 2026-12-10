package uk.gov.communities.prsdb.webapp.config

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.springframework.web.client.ResourceAccessException
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration

class SentryApiConfigTests {
    @Test
    fun `sentryClient stops waiting for Sentry to respond after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val client =
                SentryApiConfig(
                    ExternalHttpClientConfig().apply {
                        connectTimeout = Duration.ofSeconds(1)
                        readTimeout = Duration.ofMillis(100)
                    },
                ).apply {
                    baseUrl = "http://127.0.0.1:${unresponsiveServer.localPort}"
                    apiToken = "test-api-token"
                }.sentryClient()

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(ResourceAccessException::class.java) {
                        client
                            .get()
                            .uri("/api/0/organizations/test-org/uptime-stats/")
                            .retrieve()
                            .toBodilessEntity()
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, exception.cause)
        }
    }
}
