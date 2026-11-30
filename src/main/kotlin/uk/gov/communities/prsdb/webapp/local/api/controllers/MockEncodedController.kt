package uk.gov.communities.prsdb.webapp.local.api.controllers

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.util.MultiValueMap
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.HtmlUtils
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbRestController
import uk.gov.communities.prsdb.webapp.config.EncodedConfig
import uk.gov.communities.prsdb.webapp.models.dataModels.encoded.EncodedErrorResponse
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URI
import java.net.URISyntaxException
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Mocks the Encoded Gateway API endpoints we use, and Encoded's hosted PayNow page, for local development. Paths
 * mirror Encoded's own, under `/local/encoded`.
 *
 * API reference: https://docs.encoded.services/api-reference/v1
 *
 * The token endpoint returns errors in the OAuth 2.0 format, and the API endpoints in Encoded's format. Orders are
 * stored in memory, so only orders created through this mock since the app started exist.
 *
 * The mock PayNow page skips signing in and card entry: it lets you choose the payment result, which it posts back to
 * the order's return URL, as Encoded does.
 */
@Profile("local")
@PrsdbRestController
@RequestMapping("/local/encoded")
class MockEncodedController(
    @Value("http://localhost:\${server.port}/local/encoded") private val baseUrl: String,
    // Not read with @Value, as the Encoded registration is only configured with the local-no-auth and local-auth profiles
    private val clientRegistrationRepository: ClientRegistrationRepository,
    private val objectMapper: ObjectMapper,
) {
    private val orders = ConcurrentHashMap<String, StoredOrder>()

    @PostMapping("/auth2/oauth2/token", consumes = [MediaType.APPLICATION_FORM_URLENCODED_VALUE])
    fun token(
        @RequestHeader(HttpHeaders.AUTHORIZATION, required = false) authorization: String?,
        @RequestParam parameters: MultiValueMap<String, String>,
    ): ResponseEntity<String> {
        val expectedAuthorization =
            clientRegistrationRepository.findByRegistrationId(EncodedConfig.CLIENT_REGISTRATION_ID)?.let {
                "Basic " + Base64.getEncoder().encodeToString("${it.clientId}:${it.clientSecret}".toByteArray())
            }
        if (expectedAuthorization == null || authorization != expectedAuthorization) {
            return oAuthErrorResponse(HttpStatus.UNAUTHORIZED, "invalid_client", "Client authentication failed")
        }
        if (parameters.getFirst("grant_type") != "client_credentials") {
            return oAuthErrorResponse(HttpStatus.BAD_REQUEST, "unsupported_grant_type", "The grant type must be client_credentials")
        }
        val scopes = parameters.getFirst("scope").orEmpty().split(" ").filter { it.isNotEmpty() }.toSet()
        if (scopes != setOf("read", "write")) {
            return oAuthErrorResponse(HttpStatus.BAD_REQUEST, "invalid_scope", "The scope must be \"read write\"")
        }

        val token =
            JSONObject()
                .put("access_token", ACCESS_TOKEN)
                .put("token_type", "Bearer")
                .put("expires_in", TOKEN_LIFETIME_SECONDS)
                .put("scope", "read write")
        return jsonResponse(HttpStatus.OK, token.toString())
    }

    @PostMapping("/api/v1/orders")
    fun createOrders(
        @RequestHeader(HttpHeaders.AUTHORIZATION, required = false) authorization: String?,
        @RequestBody body: String,
    ): ResponseEntity<String> {
        if (authorization != "Bearer $ACCESS_TOKEN") {
            return jsonResponse(HttpStatus.UNAUTHORIZED, errorJson("Unauthorised", "The bearer token is missing or invalid."))
        }
        val requestedOrders =
            try {
                JSONArray(body)
            } catch (_: JSONException) {
                return invalidRequestDataResponse("body", "must be a JSON array of orders")
            }
        if (requestedOrders.length() == 0) {
            return invalidRequestDataResponse("body", "must contain at least one order")
        }

        // Validate every order before storing any, so a rejected request creates nothing
        val validOrders =
            (0 until requestedOrders.length()).map { index ->
                val order =
                    requestedOrders.optJSONObject(index)
                        ?: return invalidRequestDataResponse("[$index]", "must be an object")
                validateOrder(order)?.let { (field, problem) ->
                    return invalidRequestDataResponse("[$index].$field", problem)
                }
                order
            }

        return jsonResponse(HttpStatus.CREATED, JSONArray(validOrders.map { storeOrder(it).toResponseJson() }).toString())
    }

    @GetMapping("/paynow/{orderId}")
    fun payNowPage(
        @PathVariable orderId: String,
    ): ResponseEntity<String> {
        val order = orders[orderId] ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        return ResponseEntity
            .ok()
            .contentType(MediaType.TEXT_HTML)
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            // Sandboxing gives the page no origin, so like Encoded's real page its return POST is cross-site and
            // browsers don't send our SameSite=Lax session cookie with it
            .header("Content-Security-Policy", "sandbox allow-forms")
            .body(order.payNowPage())
    }

    private fun validateOrder(order: JSONObject): Pair<String, String>? {
        val totalAmount = order.opt("totalAmount") as? Number
        val oneTimeToken = order.optJSONObject("attributes")?.optJSONObject("govUkPay")?.optStringOrNull("oneTimeToken")
        val returnUrl = order.optJSONObject("paynow")?.optStringOrNull("returnUrl")
        return when {
            order.optStringOrNull("object") != "order" -> "object" to "must be \"order\""
            order.optStringOrNull("ref").isNullOrBlank() -> "ref" to "cannot be blank"
            order.optStringOrNull("currency")?.matches(CURRENCY_CODE) != true -> "currency" to "must be a 3-letter ISO 4217 code"
            totalAmount == null || totalAmount.asBigDecimal().signum() <= 0 -> "totalAmount" to "must be a number greater than zero"
            oneTimeToken.isNullOrBlank() -> "attributes.govUkPay.oneTimeToken" to "cannot be blank"
            returnUrl != null && !isValidReturnUrl(returnUrl) ->
                "paynow.returnUrl" to
                    "must be an absolute HTTP or HTTPS URL without credentials, of at most $MAX_RETURN_URL_LENGTH characters"

            else -> null
        }
    }

    private fun isValidReturnUrl(returnUrl: String): Boolean {
        val uri =
            try {
                URI(returnUrl)
            } catch (_: URISyntaxException) {
                return false
            }
        val scheme = uri.scheme?.lowercase()
        return returnUrl.length <= MAX_RETURN_URL_LENGTH &&
            (scheme == "http" || scheme == "https") &&
            !uri.host.isNullOrEmpty() &&
            uri.userInfo == null
    }

    private fun storeOrder(order: JSONObject): StoredOrder {
        val storedOrder =
            StoredOrder(
                id = UUID.randomUUID().toString(),
                creationDate = Instant.now().toString(),
                ref = order.getString("ref"),
                description = order.optStringOrNull("description"),
                currency = order.getString("currency"),
                totalAmount = (order.get("totalAmount") as Number).asBigDecimal(),
                attributes = order.optJSONObject("attributes"),
                payNowOptions = order.optJSONObject("paynow"),
            )
        orders[storedOrder.id] = storedOrder
        return storedOrder
    }

    private fun StoredOrder.toResponseJson(): JSONObject {
        val links = JSONObject().put("self", "./orders/$id")
        if (payNowOptions != null) links.put("paynow", "$baseUrl/paynow/$id")
        return JSONObject()
            .put("object", "order")
            .put("id", id)
            .put("creationDate", creationDate)
            .put("ref", ref)
            .put("description", description)
            .put("currency", currency)
            .put("totalAmount", totalAmount)
            .put("pendingAmount", totalAmount)
            .put("attributes", attributes)
            .put("paynow", payNowOptions)
            .put("links", links)
    }

    private fun StoredOrder.payNowPage(): String {
        fun hidden(
            name: String,
            value: String,
        ) = """<input type="hidden" name="$name" value="${HtmlUtils.htmlEscape(value)}">"""

        val resultForm =
            payNowOptions?.optStringOrNull("returnUrl")?.let { url ->
                """<form method="post" action="${HtmlUtils.htmlEscape(url)}">""" +
                    hidden("orderId", id) +
                    hidden("transactionId", UUID.randomUUID().toString()) +
                    PAYMENT_RESULTS.joinToString("") { (result, label) ->
                        """<button type="submit" name="result" value="$result">$label</button>"""
                    } +
                    "</form>"
            } ?: "<p>This order has no return URL, so the payment result can't be sent back.</p>"
        return """
            <!DOCTYPE html>
            <html lang="en"><head><title>Mock Encoded PayNow</title></head><body>
            <h1>Mock Encoded PayNow</h1>
            <p>Reference: ${HtmlUtils.htmlEscape(ref)}</p>
            <p>Description: ${HtmlUtils.htmlEscape(description.orEmpty())}</p>
            <p>Amount: ${HtmlUtils.htmlEscape(currency)} ${totalAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()}</p>
            $resultForm
            </body></html>
            """.trimIndent()
    }

    private fun oAuthErrorResponse(
        status: HttpStatus,
        error: String,
        description: String,
    ): ResponseEntity<String> = jsonResponse(status, JSONObject().put("error", error).put("error_description", description).toString())

    private fun invalidRequestDataResponse(
        field: String,
        problem: String,
    ): ResponseEntity<String> =
        jsonResponse(HttpStatus.BAD_REQUEST, errorJson("Request data not valid", "$field: $problem", mapOf(field to problem)))

    private fun errorJson(
        error: String,
        message: String,
        additionalInfo: Map<String, String> = emptyMap(),
    ): String = objectMapper.writeValueAsString(EncodedErrorResponse(error, message, additionalInfo))

    private fun jsonResponse(
        status: HttpStatus,
        body: String,
    ): ResponseEntity<String> = ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body)

    private fun JSONObject.optStringOrNull(key: String): String? = opt(key) as? String

    private fun Number.asBigDecimal() = BigDecimal(toString())

    private class StoredOrder(
        val id: String,
        val creationDate: String,
        val ref: String,
        val description: String?,
        val currency: String,
        val totalAmount: BigDecimal,
        val attributes: JSONObject?,
        val payNowOptions: JSONObject?,
    )

    private companion object {
        const val ACCESS_TOKEN = "local-encoded-access-token"
        const val TOKEN_LIFETIME_SECONDS = 3600
        const val MAX_RETURN_URL_LENGTH = 2048
        val CURRENCY_CODE = Regex("[A-Z]{3}")
        val PAYMENT_RESULTS = listOf("accepted" to "Accept payment", "declined" to "Decline payment", "error" to "Fail with an error")
    }
}
