package uk.gov.service.notify

import uk.gov.communities.prsdb.webapp.helpers.extensions.DurationExtensions.Companion.toTimeoutMillis
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration

// In the Notify client's package so we can override its package-private getConnection, which is the only way to set timeouts
class TimeoutNotificationClient : NotificationClient {
    private val connectionTimeoutMillis: Int
    private val responseTimeoutMillis: Int

    constructor(apiKey: String, connectionTimeout: Duration, responseTimeout: Duration) : super(apiKey) {
        this.connectionTimeoutMillis = connectionTimeout.toTimeoutMillis()
        this.responseTimeoutMillis = responseTimeout.toTimeoutMillis()
    }

    constructor(apiKey: String, baseUrl: String, connectionTimeout: Duration, responseTimeout: Duration) : super(apiKey, baseUrl) {
        this.connectionTimeoutMillis = connectionTimeout.toTimeoutMillis()
        this.responseTimeoutMillis = responseTimeout.toTimeoutMillis()
    }

    override fun getConnection(url: URL): HttpURLConnection =
        super.getConnection(url).apply {
            connectTimeout = connectionTimeoutMillis
            readTimeout = responseTimeoutMillis
        }
}
