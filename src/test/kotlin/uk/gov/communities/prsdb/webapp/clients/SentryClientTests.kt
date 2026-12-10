package uk.gov.communities.prsdb.webapp.clients

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeCheckCounts
import java.time.Instant

class SentryClientTests {
    private lateinit var mockServer: MockRestServiceServer
    private lateinit var sentryClient: SentryClient

    @BeforeEach
    fun setUp() {
        val builder = RestClient.builder().baseUrl(BASE_URL)
        mockServer = MockRestServiceServer.bindTo(builder).build()
        sentryClient = SentryClient(builder.build(), ORGANISATION_SLUG, MONITOR_ID)
    }

    @Test
    fun `getUptimeCheckCounts sums the check counts across every bucket for the configured monitor`() {
        // Arrange
        mockServer
            .expect(requestTo(EXPECTED_URL))
            .andExpect(method(HttpMethod.GET))
            .andRespond(
                withSuccess(
                    """
                    {
                        "$MONITOR_ID": [
                            [1765238400, {"success": 1438, "failure": 1, "failure_incident": 0, "missed_window": 1}],
                            [1765324800, {"success": 1430, "failure": 0, "failure_incident": 10, "missed_window": 0}]
                        ],
                        "99999": [
                            [1765238400, {"success": 5, "failure": 5, "failure_incident": 5, "missed_window": 5}]
                        ]
                    }
                    """.trimIndent(),
                    MediaType.APPLICATION_JSON,
                ),
            )

        // Act
        val counts = sentryClient.getUptimeCheckCounts(START, END)

        // Assert
        mockServer.verify()
        assertEquals(SentryUptimeCheckCounts(success = 2868, failure = 1, failureIncident = 10, missedWindow = 1), counts)
    }

    @Test
    fun `getUptimeCheckCounts returns zero counts when the monitor had no checks in the range`() {
        // Arrange
        mockServer
            .expect(requestTo(EXPECTED_URL))
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON))

        // Act
        val counts = sentryClient.getUptimeCheckCounts(START, END)

        // Assert
        assertEquals(SentryUptimeCheckCounts(), counts)
    }

    companion object {
        private const val BASE_URL = "https://sentry.test"
        private const val ORGANISATION_SLUG = "test-org"
        private const val MONITOR_ID = "12345"
        private val START = Instant.ofEpochSecond(1765238400)
        private val END = Instant.ofEpochSecond(1767830400)
        private const val EXPECTED_URL =
            "$BASE_URL/api/0/organizations/$ORGANISATION_SLUG/uptime-stats/" +
                "?uptimeDetectorId=$MONITOR_ID&since=1765238400&until=1767830400"
    }
}
