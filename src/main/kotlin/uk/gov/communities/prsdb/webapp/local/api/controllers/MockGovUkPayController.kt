package uk.gov.communities.prsdb.webapp.local.api.controllers

import org.json.JSONObject
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbRestController
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.entity.Payment
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayErrorResponse
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayPaymentStatus
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Mocks the GOV.UK Pay endpoints we use, for local development. The standard `web` payment journey and the `moto_api`
 * (MOTO payments authorised by sending card details through the API) journey are supported.
 *
 * API reference: https://docs.payments.service.gov.uk/api_reference/#api-reference
 *
 * When updating, follow the request parameters and response attributes listed on each endpoint's reference page.
 * Attributes that the real API only returns in circumstances this mock can't produce (e.g. Stripe fees, Worldpay SCA
 * exemptions, recurring payment agreements, corporate card surcharges, 3D Secure, digital wallets) are omitted, as they
 * would be for a real payment made using a test (sandbox) account.
 *
 * GOV.UK Pay's own record of each payment is mocked in memory, so it only covers payments created through this mock
 * since the app started. Any other payment (e.g. seeded by data-local.sql) is rebuilt from our payment table, using
 * the status we last recorded for it.
 *
 * A `moto_api` payment is authorised by POSTing its card details and one-time token to `/v1/auth`. The payment moves
 * straight to capturable (delayed capture) or success, to failed if using [DECLINED_CARD_NUMBER], or to error if using
 * [ERROR_CARD_NUMBER]. With [TIMEOUT_CARD_NUMBER], the request times out with a `500`, as it can with GOV.UK Pay, but
 * the payment carries on and is authorised after `gov-uk-pay.mock-card-entry-delay-seconds`. Only payments created
 * through this mock since the app started can be authorised, because one-time tokens aren't stored in our payment table.
 *
 * After the mock card page, a payment stays in progress for `gov-uk-pay.mock-card-entry-delay-seconds`, as a real
 * payment can while GOV.UK Pay finishes processing it, so that our payment processing page can be seen locally.
 *
 * Searching payments supports filtering by state, card brand and created date, with paging. It only searches the
 * payments held in memory (those created through this mock, or looked up, since the app started) rather than the
 * whole payment table, so that it stays cheap with NFT's seeded payments.
 *
 * Set `gov-uk-pay.mock-failing-calls-from-capture` to make that many of a payment's calls fail with `503`, starting
 * with its first capture, and `gov-uk-pay.mock-failing-capture-takes-payment` to choose whether that failing capture
 * still takes the payment.
 */
@Profile("local | (performance-test & nft & !production)")
@PrsdbRestController
@RequestMapping("/local/gov-uk-pay")
class MockGovUkPayController(
    @Value("\${gov-uk-pay.mock-base-url:http://localhost:\${server.port}/local/gov-uk-pay}") private val baseUrl: String,
    @Value("\${gov-uk-pay.mock-card-entry-delay-seconds}") private val cardEntryDelaySeconds: Long,
    @Value("\${gov-uk-pay.mock-failing-calls-from-capture}") private val failingCallsFromCapture: Int,
    @Value("\${gov-uk-pay.mock-failing-capture-takes-payment}") private val failingCaptureTakesPayment: Boolean,
    @Value("\${gov-uk-pay.moto-api-key}") private val motoApiKey: String,
    private val objectMapper: ObjectMapper,
    private val paymentRepository: PaymentRepository,
) {
    private val payments = ConcurrentHashMap<String, StoredPayment>()

    @PostMapping("/v1/payments")
    fun createPayment(
        @RequestBody body: String,
    ): ResponseEntity<String> {
        val request = JSONObject(body)

        val amount = request.optInt("amount", 0)
        val reference = request.optString("reference", "")
        val description = request.optString("description", "")
        val returnUrl = request.optString("return_url", "")
        val authorisationMode = request.optString("authorisation_mode", "web")

        validateCreatePaymentRequest(amount, reference, description, returnUrl, authorisationMode)?.let { error ->
            return jsonResponse(HttpStatus.UNPROCESSABLE_ENTITY, error)
        }

        val prefilledDetails = request.optJSONObject("prefilled_cardholder_details")
        val payment =
            StoredPayment(
                paymentId = generatePaymentId(),
                amount = amount,
                reference = reference,
                description = description,
                returnUrl = returnUrl,
                language = request.optString("language", "en"),
                email = request.optStringOrNull("email"),
                delayedCapture = request.optBoolean("delayed_capture", false),
                moto = request.optBoolean("moto", false),
                authorisationMode = authorisationMode,
                metadata = request.optJSONObject("metadata"),
                cardholderName = prefilledDetails?.optStringOrNull("cardholder_name"),
                billingAddress = prefilledDetails?.optJSONObject("billing_address"),
                providerId = generateProviderId(),
                chargeToken = UUID.randomUUID().toString(),
                createdDate = Instant.now().toString(),
            )
        payments[payment.paymentId] = payment
        return jsonResponse(HttpStatus.CREATED, payment.toResponseJson())
    }

    // Stands in for sending card details through the API to authorise a moto_api payment, as Encoded will. It needs no
    // bearer token: the one-time token identifies the payment, and can only be used once.
    @PostMapping("/v1/auth")
    fun authorisePayment(
        @RequestBody body: String,
    ): ResponseEntity<String> {
        val request = JSONObject(body)
        MOTO_AUTH_REQUIRED_FIELDS.firstOrNull { request.optString(it, "").isBlank() }?.let { missingField ->
            return jsonResponse(HttpStatus.UNPROCESSABLE_ENTITY, errorJson("P0101", "Missing mandatory attribute: $missingField"))
        }

        val oneTimeToken = request.getString("one_time_token")
        val payment =
            payments.values.firstOrNull { it.authorisationMode == MOTO_API_AUTHORISATION_MODE && it.chargeToken == oneTimeToken }
                ?: return jsonResponse(HttpStatus.BAD_REQUEST, errorJson("P1211", "No payment matches the one_time_token"))
        if (!payment.useOneTimeToken()) {
            return jsonResponse(HttpStatus.BAD_REQUEST, errorJson("P1212", "The one_time_token has already been used"))
        }

        val cardNumber = request.getString("card_number")
        payment.cardholderName = request.getString("cardholder_name")
        if (cardNumber == DECLINED_CARD_NUMBER) {
            payment.markFailed()
            return jsonResponse(HttpStatus.PAYMENT_REQUIRED, errorJson("P0010", "The payment was rejected"))
        }
        if (cardNumber == ERROR_CARD_NUMBER) {
            payment.markErrored()
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, errorJson("P0050", "Downstream system error"))
        }
        if (cardNumber == TIMEOUT_CARD_NUMBER) {
            payment.enterCardDetails(completesAt = Instant.now().plus(Duration.ofSeconds(cardEntryDelaySeconds)))
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, errorJson("P0050", "Downstream system error"))
        }
        payment.authorise()
        return ResponseEntity.noContent().build()
    }

    // Stands in for GOV.UK Pay's hosted card page: handed to the client as next_url, it "completes" card entry and
    // redirects back to the return_url. Once the card entry delay has passed, the payment moves to capturable (delayed
    // capture) or success.
    @GetMapping("/mock-card-page/{paymentId}")
    fun mockCardPage(
        @PathVariable paymentId: String,
    ): ResponseEntity<String> {
        val payment = findPayment(paymentId) ?: return notFound()
        payment.enterCardDetails(completesAt = Instant.now().plus(Duration.ofSeconds(cardEntryDelaySeconds)))
        val redirect = payment.returnUrl.ifBlank { "$baseUrl/v1/payments/$paymentId" }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(redirect)).build()
    }

    @GetMapping("/v1/payments/{paymentId}")
    fun getPayment(
        @PathVariable paymentId: String,
    ): ResponseEntity<String> {
        val payment = findPayment(paymentId) ?: return notFound()
        if (payment.consumeFailingCall()) return unavailable()
        return jsonResponse(HttpStatus.OK, payment.toResponseJson())
    }

    // GOV.UK Pay has an API key per account, so the MOTO API key searches the MOTO account's payments
    @GetMapping("/v1/payments")
    fun searchPayments(
        @RequestHeader(HttpHeaders.AUTHORIZATION, required = false) authorization: String?,
        @RequestParam(required = false) state: String?,
        @RequestParam("card_brand", required = false) cardBrand: String?,
        @RequestParam("from_date", required = false) fromDate: String?,
        @RequestParam("to_date", required = false) toDate: String?,
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam("display_size", defaultValue = "500") displaySize: Int,
    ): ResponseEntity<String> {
        val isMotoAccount = authorization == "Bearer $motoApiKey"
        val from = fromDate?.let { Instant.parse(it) }
        val to = toDate?.let { Instant.parse(it) }
        val matchingPayments =
            allPayments()
                .filter { it.isMotoAccount == isMotoAccount }
                .filter { state == null || it.status.name.lowercase() == state }
                // Every payment made through this mock is paid with a Visa card
                .filter { cardBrand == null || (it.cardEntered && cardBrand == MOCK_CARD_BRAND) }
                .filter { from == null || !Instant.parse(it.createdDate).isBefore(from) }
                .filter { to == null || Instant.parse(it.createdDate).isBefore(to) }
                .sortedByDescending { Instant.parse(it.createdDate) }
        val pageSize = displaySize.coerceIn(1, MAX_SEARCH_DISPLAY_SIZE)
        val pageOfPayments = matchingPayments.drop((page - 1) * pageSize).take(pageSize)
        val searchParams = mapOf("state" to state, "card_brand" to cardBrand, "from_date" to fromDate, "to_date" to toDate)
        return jsonResponse(
            HttpStatus.OK,
            """
            {
                "total": ${matchingPayments.size},
                "count": ${pageOfPayments.size},
                "page": $page,
                "results": [${pageOfPayments.joinToString(",") { it.toResponseJson() }}],
                "_links": ${searchLinksJson(searchParams, page, pageSize, matchingPayments.size)}
            }
            """.trimIndent(),
        )
    }

    private fun searchLinksJson(
        searchParams: Map<String, String?>,
        page: Int,
        pageSize: Int,
        total: Int,
    ): String {
        val lastPage = maxOf(1, (total + pageSize - 1) / pageSize)

        fun link(targetPage: Int): String {
            val href =
                UriComponentsBuilder
                    .fromUriString("$baseUrl/v1/payments")
                    .apply { searchParams.forEach { (name, value) -> if (value != null) queryParam(name, value) } }
                    .queryParam("display_size", pageSize)
                    .queryParam("page", targetPage)
                    .encode()
                    .toUriString()
            return """{ "href": ${JSONObject.quote(href)} }"""
        }

        val links =
            listOfNotNull(
                "\"self\": ${link(page)}",
                "\"first_page\": ${link(1)}",
                "\"last_page\": ${link(lastPage)}",
                if (page > 1) "\"prev_page\": ${link(page - 1)}" else null,
                if (page < lastPage) "\"next_page\": ${link(page + 1)}" else null,
            )
        return links.joinToString(prefix = "{ ", separator = ", ", postfix = " }")
    }

    @PostMapping("/v1/payments/{paymentId}/capture")
    fun capturePayment(
        @PathVariable paymentId: String,
    ): ResponseEntity<String> {
        val payment = findPayment(paymentId) ?: return notFound()
        payment.startFailingCalls(failingCallsFromCapture)
        if (payment.consumeFailingCall()) {
            if (failingCaptureTakesPayment && payment.status == GovUkPayPaymentStatus.CAPTURABLE) {
                payment.markCaptured()
            }
            return unavailable()
        }
        when (payment.status) {
            GovUkPayPaymentStatus.CAPTURABLE -> payment.markCaptured()
            GovUkPayPaymentStatus.SUCCESS -> {}
            else -> return jsonResponse(HttpStatus.CONFLICT, errorJson("P1003", "GOV.UK Pay could not capture this payment"))
        }
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/v1/payments/{paymentId}/cancel")
    fun cancelPayment(
        @PathVariable paymentId: String,
    ): ResponseEntity<String> {
        val payment = findPayment(paymentId) ?: return notFound()
        if (payment.consumeFailingCall()) return unavailable()
        if (payment.finished) {
            return jsonResponse(HttpStatus.BAD_REQUEST, errorJson("P0501", "Cancellation of payment failed"))
        }
        payment.markCancelled()
        return ResponseEntity.noContent().build()
    }

    private fun findPayment(paymentId: String): StoredPayment? {
        val payment =
            payments[paymentId]
                ?: paymentRepository.findByIdOrNull(paymentId)?.let { savedPayment ->
                    payments.computeIfAbsent(paymentId) { savedPayment.toStoredPayment() }
                }
        return payment?.also { it.completeCardEntryIfDue() }
    }

    private fun allPayments(): Collection<StoredPayment> = payments.values.onEach { it.completeCardEntryIfDue() }

    private fun Payment.toStoredPayment(): StoredPayment {
        val storedPayment =
            StoredPayment(
                paymentId = paymentId,
                amount = amountInPence,
                reference = reference,
                description = "Payment restored from the PRSDB database",
                returnUrl = "",
                language = "en",
                email = null,
                delayedCapture = true,
                moto = isMoto,
                authorisationMode = if (isMoto) MOTO_API_AUTHORISATION_MODE else "web",
                metadata = null,
                cardholderName = null,
                billingAddress = null,
                providerId = generateProviderId(),
                chargeToken = UUID.randomUUID().toString(),
                createdDate = paymentCreatedAt.toString(),
            )
        when (status) {
            PaymentStatus.CREATED -> {}
            PaymentStatus.CAPTURABLE -> storedPayment.markCapturable()
            PaymentStatus.SUCCEEDED -> storedPayment.markCaptured(lastModifiedDate ?: paymentCreatedAt)
            PaymentStatus.FAILED -> storedPayment.markFailed()
            PaymentStatus.CANCELLED, PaymentStatus.CANCELLING -> storedPayment.markCancelled()
            PaymentStatus.MANUAL_INTERVENTION -> storedPayment.markCaptured(lastModifiedDate ?: paymentCreatedAt)
        }
        return storedPayment
    }

    private fun validateCreatePaymentRequest(
        amount: Int,
        reference: String,
        description: String,
        returnUrl: String,
        authorisationMode: String,
    ): String? =
        when {
            amount <= 0 -> errorJson("P0102", "Invalid attribute value: amount. Must be a positive integer in pence")
            reference.isBlank() -> errorJson("P0101", "Missing mandatory attribute: reference")
            description.isBlank() -> errorJson("P0101", "Missing mandatory attribute: description")
            returnUrl.isBlank() && authorisationMode != MOTO_API_AUTHORISATION_MODE ->
                errorJson("P0101", "Missing mandatory attribute: return_url")

            else -> null
        }

    private fun StoredPayment.toResponseJson(): String {
        val conditionalFields =
            buildString {
                email?.let { append(""","email":${JSONObject.quote(it)}""") }
                metadata?.let { append(""","metadata":$it""") }
                if (authorisationMode != MOTO_API_AUTHORISATION_MODE) append(""","return_url":${JSONObject.quote(returnUrl)}""")
                if (cardEntered) {
                    append(""","provider_id":"$providerId"""")
                    append(""","card_details":${cardDetailsJson()}""")
                }
            }
        return """
            {
                "amount": $amount,
                "description": ${JSONObject.quote(description)},
                "reference": ${JSONObject.quote(reference)},
                "language": ${JSONObject.quote(language)},
                "state": ${stateJson()},
                "payment_id": "$paymentId",
                "payment_provider": "sandbox",
                "created_date": "$createdDate",
                "refund_summary": ${refundSummaryJson()},
                "settlement_summary": ${settlementSummaryJson()},
                "delayed_capture": $delayedCapture,
                "moto": $moto,
                "authorisation_mode": ${JSONObject.quote(authorisationMode)},
                "_links": ${linksJson()}$conditionalFields
            }
            """.trimIndent()
    }

    private fun StoredPayment.stateJson(): String {
        val statusValue = status.name.lowercase()
        return if (status == GovUkPayPaymentStatus.CANCELLED) {
            """{ "status": "$statusValue", "finished": $finished, "message": "Payment was cancelled by your service", "code": "P0040" }"""
        } else {
            """{ "status": "$statusValue", "finished": $finished }"""
        }
    }

    private fun StoredPayment.refundSummaryJson(): String {
        val (refundStatus, amountAvailable) =
            when (status) {
                GovUkPayPaymentStatus.SUCCESS -> "available" to amount
                GovUkPayPaymentStatus.CANCELLED, GovUkPayPaymentStatus.FAILED, GovUkPayPaymentStatus.ERROR -> "unavailable" to 0
                else -> "pending" to amount
            }
        return """{ "status": "$refundStatus", "amount_available": $amountAvailable, "amount_submitted": 0 }"""
    }

    private fun StoredPayment.settlementSummaryJson(): String =
        capturedAt?.let {
            """{ "capture_submit_time": "$it", "captured_date": "${LocalDate.ofInstant(it, ZoneOffset.UTC)}" }"""
        } ?: "{}"

    private fun StoredPayment.cardDetailsJson(): String {
        val billing =
            billingAddress?.toString()
                ?: """{ "line1": "10 Downing Street", "postcode": "SW1A 2AA", "city": "London", "country": "GB" }"""
        return """
            {
                "card_brand": "Visa",
                "card_type": "debit",
                "last_digits_card_number": "1234",
                "first_digits_card_number": "424242",
                "expiry_date": "12/30",
                "cardholder_name": ${JSONObject.quote(cardholderName ?: "Sherlock Holmes")},
                "billing_address": $billing
            }
            """.trimIndent()
    }

    private fun StoredPayment.linksJson(): String {
        val payment = "$baseUrl/v1/payments/$paymentId"
        val cardPage = "$baseUrl/mock-card-page/$paymentId"
        val stateLinks =
            when (status) {
                GovUkPayPaymentStatus.CREATED ->
                    if (authorisationMode == MOTO_API_AUTHORISATION_MODE) {
                        """
                        ,"auth_url_post": { "type": "application/json", "params": { "one_time_token": "$chargeToken" }, "href": "$baseUrl/v1/auth", "method": "POST" }
                        ,"cancel": { "href": "$payment/cancel", "method": "POST" }
                        """.trimIndent()
                    } else {
                        """
                        ,"next_url": { "href": "$cardPage", "method": "GET" }
                        ,"next_url_post": { "type": "application/x-www-form-urlencoded", "params": { "chargeTokenId": "$chargeToken" }, "href": "$cardPage", "method": "POST" }
                        ,"cancel": { "href": "$payment/cancel", "method": "POST" }
                        """.trimIndent()
                    }

                GovUkPayPaymentStatus.CAPTURABLE ->
                    """
                    ,"capture": { "href": "$payment/capture", "method": "POST" }
                    ,"cancel": { "href": "$payment/cancel", "method": "POST" }
                    """.trimIndent()

                else -> ""
            }
        return """
            {
                "self": { "href": "$payment", "method": "GET" },
                "events": { "href": "$payment/events", "method": "GET" },
                "refunds": { "href": "$payment/refunds", "method": "GET" }$stateLinks
            }
            """.trimIndent()
    }

    private fun errorJson(
        code: String,
        description: String,
    ): String = objectMapper.writeValueAsString(GovUkPayErrorResponse(code, description))

    private fun notFound(): ResponseEntity<String> = jsonResponse(HttpStatus.NOT_FOUND, errorJson("P0200", "Not found"))

    private fun unavailable(): ResponseEntity<String> =
        jsonResponse(HttpStatus.SERVICE_UNAVAILABLE, errorJson("P0999", "GOV.UK Pay is unavailable"))

    private fun jsonResponse(
        status: HttpStatus,
        body: String,
    ): ResponseEntity<String> = ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body)

    private fun JSONObject.optStringOrNull(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null

    private fun generatePaymentId(): String {
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        return (1..26).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    private fun generateProviderId(): String = Random.nextLong(1_000_000_000L, 9_999_999_999L).toString()

    private class StoredPayment(
        val paymentId: String,
        val amount: Int,
        val reference: String,
        val description: String,
        val returnUrl: String,
        val language: String,
        val email: String?,
        val delayedCapture: Boolean,
        val moto: Boolean,
        val authorisationMode: String,
        val metadata: JSONObject?,
        var cardholderName: String?,
        val billingAddress: JSONObject?,
        val providerId: String,
        val chargeToken: String,
        val createdDate: String,
    ) {
        var status: GovUkPayPaymentStatus = GovUkPayPaymentStatus.CREATED
            private set

        var cardEntered: Boolean = false
            private set

        var capturedAt: Instant? = null
            private set

        val finished: Boolean
            get() = status in GovUkPayPaymentStatus.FINISHED_STATUSES

        val isMotoAccount: Boolean
            get() = authorisationMode == MOTO_API_AUTHORISATION_MODE

        private var cardEntryCompletesAt: Instant? = null

        private var isOneTimeTokenUsed = false

        private var haveFailingCallsStarted = false
        private var failingCallsRemaining = 0

        // A payment can't be authorised once it's been cancelled, so its token counts as used
        @Synchronized
        fun useOneTimeToken(): Boolean {
            if (isOneTimeTokenUsed || status != GovUkPayPaymentStatus.CREATED) return false
            isOneTimeTokenUsed = true
            return true
        }

        @Synchronized
        fun authorise() {
            if (delayedCapture) markCapturable() else markCaptured()
        }

        @Synchronized
        fun startFailingCalls(calls: Int) {
            if (haveFailingCallsStarted) return
            haveFailingCallsStarted = true
            failingCallsRemaining = calls
        }

        @Synchronized
        fun consumeFailingCall(): Boolean {
            if (failingCallsRemaining <= 0) return false
            failingCallsRemaining--
            return true
        }

        @Synchronized
        fun enterCardDetails(completesAt: Instant) {
            cardEntryCompletesAt = completesAt
            completeCardEntryIfDue()
        }

        @Synchronized
        fun completeCardEntryIfDue() {
            val completesAt = cardEntryCompletesAt ?: return
            if (Instant.now().isBefore(completesAt)) {
                return
            }
            cardEntryCompletesAt = null
            // The payment may have been cancelled while card entry was completing
            if (status != GovUkPayPaymentStatus.CREATED) {
                return
            }
            authorise()
        }

        fun markCapturable() {
            status = GovUkPayPaymentStatus.CAPTURABLE
            cardEntered = true
        }

        fun markCaptured(at: Instant = Instant.now()) {
            status = GovUkPayPaymentStatus.SUCCESS
            cardEntered = true
            capturedAt = at
        }

        fun markFailed() {
            status = GovUkPayPaymentStatus.FAILED
        }

        fun markErrored() {
            status = GovUkPayPaymentStatus.ERROR
        }

        fun markCancelled() {
            status = GovUkPayPaymentStatus.CANCELLED
        }
    }

    companion object {
        private const val MOTO_API_AUTHORISATION_MODE = "moto_api"

        private const val MOCK_CARD_BRAND = "visa"

        private const val MAX_SEARCH_DISPLAY_SIZE = 500

        private val MOTO_AUTH_REQUIRED_FIELDS = listOf("one_time_token", "card_number", "cvc", "expiry_date", "cardholder_name")

        // GOV.UK Pay's test card numbers. This mock accepts any other card number
        const val SUCCESSFUL_CARD_NUMBER = "4444333322221111"

        const val DECLINED_CARD_NUMBER = "4000000000000002"

        const val ERROR_CARD_NUMBER = "4000000000000119"

        // Only recognised by this mock, as GOV.UK Pay has no test card for a timeout
        const val TIMEOUT_CARD_NUMBER = "4000000000000051"
    }
}
