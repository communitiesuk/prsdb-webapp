package uk.gov.communities.prsdb.webapp.local.api.controllers

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.springframework.beans.factory.annotation.Qualifier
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
import org.springframework.web.client.RestClient
import org.springframework.web.util.HtmlUtils
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbRestController
import uk.gov.communities.prsdb.webapp.config.EncodedConfig
import uk.gov.communities.prsdb.webapp.config.MockEncodedConfig
import uk.gov.communities.prsdb.webapp.models.dataModels.encoded.EncodedErrorResponse
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URI
import java.net.URISyntaxException
import java.time.Instant
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Mocks the Encoded Gateway API endpoints we use, and Encoded's hosted PayNow page, for local development. Paths
 * mirror Encoded's own, under `/local/encoded`.
 *
 * API reference: https://docs.encoded.services/api-reference/v1
 * PayNow guide: https://docs.encoded.services/payment-flows/v1/paynow
 *
 * The mock PayNow page skips signing in and card entry: you choose a test card, and it authorises the order's GOV.UK Pay
 * payment with it, as Encoded does. It then posts the result back to the order's return URL, automatically if the
 * payment was accepted, otherwise when you choose to return to the merchant. Each order only has one transaction, as
 * its one-time token can only be used once.
 *
 * To mock Encoded not returning the agent (e.g. if they cancel or the result is uncertain), leave the page without
 * returning to the merchant.
 */
@Profile("local")
@PrsdbRestController
@RequestMapping("/local/encoded")
class MockEncodedController(
    @Value("http://localhost:\${server.port}/local/encoded") private val baseUrl: String,
    // Not read with @Value, as the Encoded registration is only configured with the local-no-auth and local-auth profiles
    private val clientRegistrationRepository: ClientRegistrationRepository,
    private val objectMapper: ObjectMapper,
    @Qualifier(MockEncodedConfig.GOV_UK_PAY_CLIENT) private val govUkPayClient: RestClient,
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
            return oAuthErrorResponse(HttpStatus.UNAUTHORIZED, "invalid_client")
        }
        val scopes = parameters.getFirst("scope")?.split(" ")?.toSet()
        if (parameters.getFirst("grant_type") != "client_credentials" || scopes != setOf("read", "write")) {
            return oAuthErrorResponse(HttpStatus.BAD_REQUEST, "invalid_request")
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

        val validOrders =
            (0 until requestedOrders.length()).map { index ->
                val order =
                    requestedOrders.optJSONObject(index)
                        ?: return invalidRequestDataResponse("[$index]", "must be an object")
                findInvalidField(order)?.let {
                    return invalidRequestDataResponse("[$index].${it.field}", it.problem)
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
        return htmlResponse(order.payNowPage(), PAGE_SANDBOX)
    }

    // A GET, as Encoded's pages are cross-site to us, and browsers only send our session cookie cross-site with GETs
    @GetMapping("/paynow/{orderId}/transaction")
    fun transactionPage(
        @PathVariable orderId: String,
        @RequestParam scenario: String,
    ): ResponseEntity<String> {
        val order = orders[orderId] ?: return ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        val payNowScenario =
            PayNowScenario.entries.firstOrNull { it.name == scenario }
                ?: return ResponseEntity.status(HttpStatus.BAD_REQUEST).build()

        val (transaction, isNewTransaction) =
            order.findOrProcessTransaction {
                Transaction(
                    id = UUID.randomUUID().toString(),
                    authorisation = payNowScenario.cardNumber?.let { authoriseGovUkPayPayment(order, it) },
                )
            }
        // Only the first time the page is shown, so going back to it doesn't return the agent again
        val returnsAutomatically = isNewTransaction && transaction.result == ACCEPTED_RESULT && order.returnUrl != null
        return htmlResponse(
            order.transactionPage(transaction, isNewTransaction, returnsAutomatically),
            if (returnsAutomatically) "$PAGE_SANDBOX allow-scripts" else PAGE_SANDBOX,
        )
    }

    private fun authoriseGovUkPayPayment(
        order: StoredOrder,
        cardNumber: String,
    ): GovUkPayAuthorisation {
        val authorisation =
            JSONObject()
                .put("one_time_token", order.oneTimeToken)
                .put("card_number", cardNumber)
                .put("cvc", "123")
                .put("expiry_date", YearMonth.now().plusYears(1).format(EXPIRY_DATE_FORMAT))
                .put("cardholder_name", order.cardholderName)
        val response =
            govUkPayClient
                .post()
                .uri("/v1/auth")
                .contentType(MediaType.APPLICATION_JSON)
                .body(authorisation.toString())
                .retrieve()
                // Error responses decide the payment result, so aren't thrown
                .onStatus({ it.isError }) { _, _ -> }
                .toEntity(String::class.java)
        return GovUkPayAuthorisation(response.statusCode.value(), response.body?.let(::findErrorCode))
    }

    private fun findErrorCode(responseBody: String): String? =
        try {
            JSONObject(responseBody).optStringOrNull("code")
        } catch (_: JSONException) {
            null
        }

    private fun htmlResponse(
        body: String,
        sandbox: String,
    ): ResponseEntity<String> =
        ResponseEntity
            .ok()
            .contentType(MediaType.TEXT_HTML)
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            // Gives the page an opaque origin, so its form submissions are cross-site to us, like those from Encoded's pages
            .header("Content-Security-Policy", sandbox)
            .body(body)

    private fun findInvalidField(order: JSONObject): InvalidField? {
        val totalAmount = order.opt("totalAmount") as? Number
        val oneTimeToken = order.optJSONObject("attributes")?.optJSONObject("govUkPay")?.optStringOrNull("oneTimeToken")
        val returnUrl = order.optJSONObject("paynow")?.optStringOrNull("returnUrl")
        val billingCustomer = order.optJSONObject("billingCustomer")?.takeIf { it.optStringOrNull("object") == "customer" }
        return when {
            order.optStringOrNull("object") != "order" -> InvalidField("object", "must be \"order\"")
            order.optStringOrNull("ref").isNullOrBlank() -> InvalidField("ref", "cannot be blank")
            order.optStringOrNull("currency")?.matches(CURRENCY_CODE) != true ->
                InvalidField("currency", "must be a 3-letter ISO 4217 code")

            totalAmount == null || totalAmount.asBigDecimal().signum() <= 0 ->
                InvalidField("totalAmount", "must be a number greater than zero")

            oneTimeToken.isNullOrBlank() -> InvalidField("attributes.govUkPay.oneTimeToken", "cannot be blank")
            billingCustomer == null -> InvalidField("billingCustomer", "must be a customer object")
            !billingCustomer.hasValidName("forename", isRequired = false) ->
                InvalidField("billingCustomer.forename", "must be a non-blank string of at most $MAX_NAME_LENGTH characters")
            !billingCustomer.hasValidName("surname", isRequired = true) ->
                InvalidField("billingCustomer.surname", "must be a non-blank string of at most $MAX_NAME_LENGTH characters")
            returnUrl != null && !isValidReturnUrl(returnUrl) ->
                InvalidField(
                    "paynow.returnUrl",
                    "must be an absolute HTTP or HTTPS URL without credentials, of at most $MAX_RETURN_URL_LENGTH characters",
                )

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

    // Encoded's customer names are optional, but GOV.UK Pay needs a cardholder name, so the mock requires a surname
    private fun JSONObject.hasValidName(
        key: String,
        isRequired: Boolean,
    ): Boolean {
        if (!has(key)) return !isRequired
        val name = opt(key) as? String ?: return false
        return name.isNotBlank() && name.length <= MAX_NAME_LENGTH
    }

    private fun storeOrder(order: JSONObject): StoredOrder {
        val attributes = order.getJSONObject("attributes")
        val payNowOptions = order.optJSONObject("paynow")
        val billingCustomer = order.getJSONObject("billingCustomer")
        val storedOrder =
            StoredOrder(
                id = UUID.randomUUID().toString(),
                creationDate = Instant.now().toString(),
                ref = order.getString("ref"),
                description = order.optStringOrNull("description"),
                currency = order.getString("currency"),
                totalAmount = (order.get("totalAmount") as Number).asBigDecimal(),
                attributes = attributes,
                payNowOptions = payNowOptions,
                oneTimeToken = attributes.getJSONObject("govUkPay").getString("oneTimeToken"),
                returnUrl = payNowOptions?.optStringOrNull("returnUrl"),
                cardholderName =
                    listOfNotNull(billingCustomer.optStringOrNull("forename"), billingCustomer.getString("surname"))
                        .joinToString(" ") { it.trim() },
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
        val scenarioForm =
            """<form method="get" action="$baseUrl/paynow/$id/transaction">""" +
                PayNowScenario.entries.joinToString("") {
                    """<button type="submit" name="scenario" value="${it.name}">${it.label}</button>"""
                } +
                "</form>"
        return htmlPage(
            """
            <p>Reference: ${HtmlUtils.htmlEscape(ref)}</p>
            <p>Description: ${HtmlUtils.htmlEscape(description.orEmpty())}</p>
            <p>Amount: ${HtmlUtils.htmlEscape(currency)} ${totalAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()}</p>
            $scenarioForm
            <p>To cancel, leave this page. Encoded doesn't return you to the merchant if you cancel.</p>
            """.trimIndent(),
        )
    }

    private fun StoredOrder.transactionPage(
        transaction: Transaction,
        isNewTransaction: Boolean,
        returnsAutomatically: Boolean,
    ): String {
        fun hidden(
            name: String,
            value: String,
        ) = """<input type="hidden" name="$name" value="${HtmlUtils.htmlEscape(value)}">"""

        val returnForm =
            returnUrl?.let { url ->
                """<form id="return-form" method="post" action="${HtmlUtils.htmlEscape(url)}">""" +
                    hidden("orderId", id) +
                    hidden("transactionId", transaction.id) +
                    hidden("result", transaction.result) +
                    """<button type="submit">Return to merchant</button>""" +
                    "</form>"
            } ?: "<p>This order has no return URL, so you can't be returned to the merchant.</p>"
        val autoReturnScript = if (returnsAutomatically) "<script>document.getElementById('return-form').submit()</script>" else ""
        val revisitNotice =
            if (isNewTransaction) "" else "<p>This order's payment has already been processed, so its result is shown again.</p>"
        val authorisation = transaction.authorisation
        val authorisationOutcome =
            if (authorisation == null) {
                "Encoded blocked the payment, so didn't send it to GOV.UK Pay to authorise"
            } else {
                "GOV.UK Pay responded to the authorisation with HTTP ${authorisation.status}" +
                    (authorisation.errorCode?.let { " (${HtmlUtils.htmlEscape(it)})" } ?: "")
            }
        return htmlPage(
            """
            $revisitNotice
            <p>Payment result: ${HtmlUtils.htmlEscape(transaction.result)}</p>
            <p>$authorisationOutcome</p>
            $returnForm
            $autoReturnScript
            """.trimIndent(),
        )
    }

    private fun htmlPage(content: String): String =
        """
        |<!DOCTYPE html>
        |<html lang="en"><head><title>Mock Encoded PayNow</title></head><body>
        |<h1>Mock Encoded PayNow</h1>
        |$content
        |</body></html>
        """.trimMargin()

    private fun oAuthErrorResponse(
        status: HttpStatus,
        error: String,
    ): ResponseEntity<String> = jsonResponse(status, JSONObject().put("error", error).toString())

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
        val attributes: JSONObject,
        val payNowOptions: JSONObject?,
        val oneTimeToken: String,
        val returnUrl: String?,
        val cardholderName: String,
    ) {
        private var transaction: Transaction? = null

        // Returns the order's transaction, and whether this call processed it
        @Synchronized
        fun findOrProcessTransaction(process: () -> Transaction): Pair<Transaction, Boolean> {
            transaction?.let { return it to false }
            return process().also { transaction = it } to true
        }
    }

    private class Transaction(
        val id: String,
        val authorisation: GovUkPayAuthorisation?,
    ) {
        val result: String
            get() = authorisation?.result ?: BLOCKED_RESULT
    }

    private class InvalidField(
        val field: String,
        val problem: String,
    )

    private class GovUkPayAuthorisation(
        val status: Int,
        val errorCode: String?,
    ) {
        val result: String
            get() =
                when (status) {
                    HttpStatus.NO_CONTENT.value() -> ACCEPTED_RESULT
                    HttpStatus.PAYMENT_REQUIRED.value() -> DECLINED_RESULT
                    else -> ERROR_RESULT
                }
    }

    private enum class PayNowScenario(
        val label: String,
        val cardNumber: String?,
    ) {
        SUCCESSFUL_CARD("Pay with a card that's accepted", MockGovUkPayController.SUCCESSFUL_CARD_NUMBER),
        DECLINED_CARD("Pay with a card that's declined", MockGovUkPayController.DECLINED_CARD_NUMBER),
        ERROR_CARD("Pay with a card that fails with an error", MockGovUkPayController.ERROR_CARD_NUMBER),
        TIMEOUT_CARD("Pay with a card that times out, then is accepted", MockGovUkPayController.TIMEOUT_CARD_NUMBER),
        BLOCKED("Have Encoded block the payment", null),
    }

    private companion object {
        const val ACCESS_TOKEN = "local-encoded-access-token"
        const val TOKEN_LIFETIME_SECONDS = 3600
        const val MAX_RETURN_URL_LENGTH = 2048
        const val MAX_NAME_LENGTH = 100
        const val PAGE_SANDBOX = "sandbox allow-forms"
        const val ACCEPTED_RESULT = "accepted"
        const val DECLINED_RESULT = "declined"
        const val ERROR_RESULT = "error"
        const val BLOCKED_RESULT = "blocked"
        val CURRENCY_CODE = Regex("[A-Z]{3}")
        val EXPIRY_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/yy")
    }
}
