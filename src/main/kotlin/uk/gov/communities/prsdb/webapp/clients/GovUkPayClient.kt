package uk.gov.communities.prsdb.webapp.clients

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import uk.gov.communities.prsdb.webapp.exceptions.GovUkPayException
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayAccount
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCardBrand
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCreateMotoPaymentRequest
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCreatePaymentRequest
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCreatedMotoPayment
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCreatedPayment
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayErrorResponse
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayPayment
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayPaymentStatus
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPaySearchPaymentsResponse
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * API reference: https://docs.payments.service.gov.uk/api_reference/
 *
 * Locally, requests are served by [uk.gov.communities.prsdb.webapp.local.api.controllers.MockGovUkPayController].
 */
@Service
class GovUkPayClient(
    @Qualifier("gov-uk-pay-client") private val client: RestClient,
    @Qualifier("gov-uk-pay-moto-client") private val motoClient: RestClient,
    @Value("\${gov-uk-pay.rate-limit-retry-delays-ms:1000,2000}") private val rateLimitRetryDelaysMs: List<Long>,
    @Value("\${gov-uk-pay.payment-status-retry-delay}") private val paymentStatusRetryDelay: Duration,
) {
    fun createPayment(request: GovUkPayCreatePaymentRequest): GovUkPayCreatedPayment {
        val payment = postCreatePayment(client, request, "create payment")
        val nextUrl =
            payment.links.nextUrl?.href
                ?: throw GovUkPayException("GOV.UK Pay create payment response for payment ${payment.paymentId} had no next_url")

        return GovUkPayCreatedPayment(payment = payment, nextUrl = nextUrl)
    }

    fun createMotoPayment(request: GovUkPayCreateMotoPaymentRequest): GovUkPayCreatedMotoPayment {
        val payment = postCreatePayment(motoClient, request, "create MOTO payment")
        val oneTimeToken =
            payment.links.authUrlPost?.params?.oneTimeToken
                ?: throw GovUkPayException(
                    "GOV.UK Pay create MOTO payment response for payment ${payment.paymentId} had no one_time_token",
                )

        return GovUkPayCreatedMotoPayment(payment = payment, oneTimeToken = oneTimeToken)
    }

    fun capturePayment(
        paymentId: String,
        account: GovUkPayAccount = GovUkPayAccount.ONLINE,
    ) {
        sendWithRateLimitRetries {
            clientFor(account)
                .post()
                .uri("/v1/payments/{paymentId}/capture", paymentId)
                .retrieve()
                .requireStatus(HttpStatus.NO_CONTENT, "capture payment")
                .toBodilessEntity()
        }
    }

    fun cancelPayment(
        paymentId: String,
        account: GovUkPayAccount = GovUkPayAccount.ONLINE,
    ) {
        sendWithRateLimitRetries {
            clientFor(account)
                .post()
                .uri("/v1/payments/{paymentId}/cancel", paymentId)
                .retrieve()
                .requireStatus(HttpStatus.NO_CONTENT, "cancel payment")
                .toBodilessEntity()
        }
    }

    fun getPayment(
        paymentId: String,
        account: GovUkPayAccount = GovUkPayAccount.ONLINE,
    ): GovUkPayPayment =
        sendWithRateLimitRetries {
            clientFor(account)
                .get()
                .uri("/v1/payments/{paymentId}", paymentId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body<GovUkPayPayment>()
        } ?: throw GovUkPayException("GOV.UK Pay get payment response for payment $paymentId had no body")

    fun getPaymentWithRetry(
        paymentId: String,
        account: GovUkPayAccount = GovUkPayAccount.ONLINE,
    ): GovUkPayPayment =
        try {
            getPayment(paymentId, account)
        } catch (exception: GovUkPayException) {
            if (!exception.isTransient()) throw exception
            try {
                waitBeforeRetrying(paymentStatusRetryDelay)
                getPayment(paymentId, account)
            } catch (retryException: GovUkPayException) {
                retryException.addSuppressed(exception)
                throw retryException
            }
        }

    // Search payments: https://docs.payments.service.gov.uk/api_reference/search_payments_reference/
    // from is inclusive and to is exclusive
    fun countPayments(
        state: GovUkPayPaymentStatus,
        cardBrand: GovUkPayCardBrand,
        from: Instant,
        to: Instant,
        account: GovUkPayAccount = GovUkPayAccount.ONLINE,
    ): Int =
        sendWithRateLimitRetries {
            clientFor(account)
                .get()
                .uri { uriBuilder ->
                    uriBuilder
                        .path("/v1/payments")
                        .queryParam("state", state.name.lowercase())
                        .queryParam("card_brand", cardBrand.apiValue)
                        .queryParam("from_date", formatSearchDate(from))
                        .queryParam("to_date", formatSearchDate(to))
                        .queryParam("display_size", 1)
                        .build()
                }.accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body<GovUkPaySearchPaymentsResponse>()
        }?.total ?: throw GovUkPayException("GOV.UK Pay search payments response had no body")

    // GOV.UK Pay only accepts search dates to the second
    private fun formatSearchDate(instant: Instant): String = DateTimeFormatter.ISO_INSTANT.format(instant.truncatedTo(ChronoUnit.SECONDS))

    private fun postCreatePayment(
        client: RestClient,
        request: Any,
        operation: String,
    ): GovUkPayPayment =
        sendWithRateLimitRetries {
            client
                .post()
                .uri("/v1/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .requireStatus(HttpStatus.CREATED, operation)
                .body<GovUkPayPayment>()
        } ?: throw GovUkPayException("GOV.UK Pay $operation response had no body")

    private fun clientFor(account: GovUkPayAccount): RestClient =
        when (account) {
            GovUkPayAccount.ONLINE -> client
            GovUkPayAccount.MOTO -> motoClient
        }

    // GOV.UK Pay rejects rate-limited requests without acting on them, so retrying after a 429 is safe for every endpoint
    // Rate limits: https://docs.payments.service.gov.uk/api_reference/#rate-limits
    private fun <T> sendWithRateLimitRetries(request: () -> T): T {
        for (delayMs in rateLimitRetryDelaysMs) {
            try {
                return send(request)
            } catch (exception: GovUkPayException) {
                if (exception.httpStatus?.value() != HttpStatus.TOO_MANY_REQUESTS.value()) throw exception
            }
            waitBeforeRetrying(Duration.ofMillis(delayMs))
        }
        return send(request)
    }

    private fun waitBeforeRetrying(delay: Duration) {
        try {
            Thread.sleep(delay)
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            throw GovUkPayException("Interrupted while waiting to retry a GOV.UK Pay request", exception)
        }
    }

    private fun GovUkPayException.isTransient(): Boolean = httpStatus?.is5xxServerError() ?: (cause is ResourceAccessException)

    private fun <T> send(request: () -> T): T =
        try {
            request()
        } catch (exception: RestClientResponseException) {
            val errorResponse = exception.govUkPayErrorResponseOrNull()
            throw GovUkPayException(exception.statusCode, errorResponse?.code, errorResponse?.description, exception)
        } catch (exception: RestClientException) {
            throw GovUkPayException("GOV.UK Pay request failed: ${exception.message}", exception)
        }

    private fun RestClient.ResponseSpec.requireStatus(
        expectedStatus: HttpStatus,
        operation: String,
    ): RestClient.ResponseSpec =
        onStatus({ !it.isError && it.value() != expectedStatus.value() }) { _, response ->
            throw GovUkPayException(
                "GOV.UK Pay responded to $operation with HTTP status ${response.statusCode.value()} instead of ${expectedStatus.value()}",
            )
        }

    // Error responses from outside GOV.UK Pay (e.g. a gateway error page) may not be JSON
    private fun RestClientResponseException.govUkPayErrorResponseOrNull(): GovUkPayErrorResponse? =
        try {
            getResponseBodyAs(GovUkPayErrorResponse::class.java)
        } catch (exception: RestClientException) {
            null
        }
}
