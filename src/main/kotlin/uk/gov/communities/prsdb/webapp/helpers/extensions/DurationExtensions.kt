package uk.gov.communities.prsdb.webapp.helpers.extensions

import java.time.Duration

class DurationExtensions {
    companion object {
        // HttpURLConnection timeouts are Int milliseconds, where 0 means wait indefinitely
        fun Duration.toTimeoutMillis(): Int {
            val millis = toMillis()
            require(millis in 1..Int.MAX_VALUE) { "HTTP timeout must be between 1ms and ${Int.MAX_VALUE}ms" }
            return millis.toInt()
        }
    }
}
