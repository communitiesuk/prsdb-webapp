package uk.gov.service.notify

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.time.Duration

class TimeoutNotificationClientTests {
    @Test
    fun `requests stop waiting for Notify to respond after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val client =
                TimeoutNotificationClient(
                    API_KEY,
                    "http://127.0.0.1:${unresponsiveServer.localPort}",
                    Duration.ofSeconds(1),
                    Duration.ofMillis(100),
                )

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows<NotificationClientException> { client.getNotificationById("notification-id") }
                }

            // Assert
            assertInstanceOf(SocketTimeoutException::class.java, exception.cause)
        }
    }

    @ParameterizedTest
    @ValueSource(longs = [0, 2147483648])
    fun `rejects timeouts that HttpURLConnection can't apply`(timeoutMillis: Long) {
        assertThrows<IllegalArgumentException> {
            TimeoutNotificationClient(API_KEY, Duration.ofSeconds(1), Duration.ofMillis(timeoutMillis))
        }
    }

    companion object {
        // Notify validates the key format: name-<service id uuid>-<secret uuid>
        private const val API_KEY = "test_key-00000000-0000-0000-0000-000000000000-00000000-0000-0000-0000-000000000000"
    }
}
