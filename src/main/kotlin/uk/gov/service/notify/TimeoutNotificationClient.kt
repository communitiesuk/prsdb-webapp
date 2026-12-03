package uk.gov.service.notify

import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration

// In the Notify client's package so we can override its package-private getConnection, which is the only way to set timeouts
class TimeoutNotificationClient : NotificationClient {
    private val connectionTimeout: Duration
    private val responseTimeout: Duration

    constructor(apiKey: String, connectionTimeout: Duration, responseTimeout: Duration) : super(apiKey) {
        this.connectionTimeout = connectionTimeout
        this.responseTimeout = responseTimeout
    }

    constructor(apiKey: String, baseUrl: String, connectionTimeout: Duration, responseTimeout: Duration) : super(apiKey, baseUrl) {
        this.connectionTimeout = connectionTimeout
        this.responseTimeout = responseTimeout
    }

    override fun getConnection(url: URL): HttpURLConnection =
        super.getConnection(url).apply {
            connectTimeout = connectionTimeout.toMillis().toInt()
            readTimeout = responseTimeout.toMillis().toInt()
        }
}
