package uk.gov.communities.prsdb.webapp.clients

import org.apache.http.HttpException
import org.json.JSONException
import org.json.JSONObject
import uk.gov.communities.prsdb.webapp.exceptions.RateLimitExceededException
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class OsDownloadsClient(
    private val client: HttpClient,
    private val baseURL: String,
    private val apiKey: String,
    private val connectTimeout: Duration,
    private val readTimeout: Duration,
) {
    fun getDataPackageVersionHistory(dataPackageId: String): String = getResponse("/dataPackages/$dataPackageId/versions").body()

    fun getDataPackageVersionDetails(
        dataPackageId: String,
        versionId: String,
    ): String = getResponse("/dataPackages/$dataPackageId/versions/$versionId").body()

    fun getDataPackageVersionFile(
        dataPackageId: String,
        versionId: String,
        fileName: String,
    ): InputStream {
        val response = getResponse("/dataPackages/$dataPackageId/versions/$versionId/downloads?fileName=$fileName")
        val redirectUri = getRedirectUri(response)
        return getFileDownloadStream(redirectUri)
    }

    private fun getResponse(endpoint: String): HttpResponse<String> {
        val request: HttpRequest =
            HttpRequest
                .newBuilder()
                .header("key", apiKey)
                .uri(URI.create(baseURL + endpoint))
                .build()

        val response = sendWithTimeout(request, HttpResponse.BodyHandlers.ofString())

        return when (response.statusCode()) {
            200 -> response
            307 -> response
            429 -> throw RateLimitExceededException("Rate limit exceeded for OS Downloads requests")
            else -> throw HttpException(getErrorMessage(response))
        }
    }

    private fun getFileDownloadStream(uri: URI): InputStream {
        val connection =
            (uri.toURL().openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = timeoutMillis(this@OsDownloadsClient.connectTimeout)
                readTimeout = timeoutMillis(this@OsDownloadsClient.readTimeout)
            }
        try {
            val statusCode = connection.responseCode
            if (statusCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                throw HttpException("Error $statusCode: Unable to download file from OS Downloads")
            }
            return connection.inputStream
        } catch (exception: IOException) {
            connection.disconnect()
            throw exception
        }
    }

    private fun timeoutMillis(timeout: Duration): Int {
        val millis = timeout.toMillis()
        require(millis in 1..Int.MAX_VALUE) { "HTTP timeout must be between 1ms and ${Int.MAX_VALUE}ms" }
        return millis.toInt()
    }

    // HttpRequest.timeout's coverage differs between JDK versions, so we enforce a deadline for metadata responses.
    private fun <T> sendWithTimeout(
        request: HttpRequest,
        bodyHandler: HttpResponse.BodyHandler<T>,
    ): HttpResponse<T> {
        val responseFuture = client.sendAsync(request, bodyHandler)
        return try {
            responseFuture.get(readTimeout.toMillis(), TimeUnit.MILLISECONDS)
        } catch (exception: TimeoutException) {
            responseFuture.cancel(true)
            throw HttpTimeoutException("No response from OS Downloads within $readTimeout")
        } catch (exception: InterruptedException) {
            responseFuture.cancel(true)
            throw exception
        } catch (exception: ExecutionException) {
            throw exception.cause ?: exception
        }
    }

    private fun getRedirectUri(response: HttpResponse<String>): URI {
        val redirectUriString =
            response.headers().firstValue("location").orElseThrow {
                HttpException("307 response from OS Downloads missing 'location' header")
            }
        return URI.create(redirectUriString)
    }

    private fun getErrorMessage(response: HttpResponse<String>): String {
        val errorMessage =
            try {
                JSONObject(response.body()).getString("message")
            } catch (exception: JSONException) {
                println("Warn: Unexpected error response format from OS Downloads - ${exception.message}")
                response.body()
            }

        return "Error ${response.statusCode()}: $errorMessage"
    }
}
