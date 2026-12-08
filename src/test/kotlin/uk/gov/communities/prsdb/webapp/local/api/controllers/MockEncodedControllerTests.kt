package uk.gov.communities.prsdb.webapp.local.api.controllers

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.matchesPattern
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.startsWith
import org.json.JSONArray
import org.json.JSONObject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.servlet.client.MockMvcClientHttpRequestFactory
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.clients.EncodedClient
import uk.gov.communities.prsdb.webapp.config.EncodedConfig
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.services.EncodedOrderService
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MockEncodedControllerTests {
    private val clientRegistrationRepository = InMemoryClientRegistrationRepository(CLIENT_REGISTRATION)
    private val govUkPayClientBuilder = RestClient.builder().baseUrl(GOV_UK_PAY_BASE_URL)
    private val govUkPayServer = MockRestServiceServer.bindTo(govUkPayClientBuilder).build()
    private val mvc =
        MockMvcBuilders
            .standaloneSetup(
                MockEncodedController(BASE_URL, clientRegistrationRepository, ObjectMapper(), govUkPayClientBuilder.build()),
            ).build()

    @AfterEach
    fun verifyGovUkPayRequests() {
        govUkPayServer.verify()
    }

    @Test
    fun `token endpoint returns a bearer token for the configured client credentials`() {
        mvc
            .perform(tokenRequest())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.access_token").isNotEmpty)
            .andExpect(jsonPath("$.token_type").value("Bearer"))
            .andExpect(jsonPath("$.expires_in").value(3600))
            .andExpect(jsonPath("$.scope").value("read write"))
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["$CLIENT_ID:wrong-secret", "wrong-client-id:$CLIENT_SECRET"])
    fun `token endpoint rejects missing or incorrect client credentials`(credentials: String?) {
        mvc
            .perform(tokenRequest(authorization = credentials?.let { basicAuthorization(it) }))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.error").value("invalid_client"))
    }

    @ParameterizedTest
    @CsvSource(
        "authorization_code, read write",
        "client_credentials, read",
    )
    fun `token endpoint rejects an unsupported grant type or scope`(
        grantType: String,
        scope: String,
    ) {
        mvc
            .perform(tokenRequest(grantType = grantType, scope = scope))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("invalid_request"))
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["Bearer wrong-token"])
    fun `creating orders is rejected without the access token`(authorization: String?) {
        mvc
            .perform(createOrdersRequest(ordersBody(order()), authorization))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.error").value("Unauthorised"))
    }

    @Test
    fun `creating an order returns it with an ID and a PayNow link`() {
        val response =
            mvc
                .perform(createOrdersRequest(ordersBody(order())))
                .andExpect(status().isCreated)
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn()
                .response.contentAsString

        val createdOrder = JSONArray(response).getJSONObject(0)
        assertEquals("$BASE_URL/paynow/${createdOrder.getString("id")}", createdOrder.payNowLink())
    }

    @Test
    fun `a created order includes the standard response fields`() {
        mvc
            .perform(createOrdersRequest(ordersBody(order())))
            .andExpect(jsonPath("$[0].object").value("order"))
            .andExpect(jsonPath("$[0].creationDate").isNotEmpty)
            .andExpect(jsonPath("$[0].ref").value(REFERENCE))
            .andExpect(jsonPath("$[0].description").value("Registration fee"))
            .andExpect(jsonPath("$[0].currency").value("GBP"))
            .andExpect(jsonPath("$[0].totalAmount").value(65.0))
            .andExpect(jsonPath("$[0].pendingAmount").value(65.0))
            .andExpect(jsonPath("$[0].attributes.govUkPay.paymentId").value("gov-uk-pay-payment-id"))
            .andExpect(jsonPath("$[0].paynow.returnUrl").value(RETURN_URL))
            .andExpect(jsonPath("$[0].links.self", startsWith("./orders/")))
    }

    @Test
    fun `creating an order without PayNow options returns no PayNow link`() {
        val createdOrder = createOrders(order(payNowOptions = null)).getJSONObject(0)

        assertFalse(createdOrder.getJSONObject("links").has("paynow"))
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreateOrdersBodies")
    fun `creating orders rejects an invalid request`(body: String) {
        mvc
            .perform(createOrdersRequest(body))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("Request data not valid"))
    }

    @Test
    fun `PayNow page lets the agent choose each card or have the payment blocked`() {
        val createdOrder = createOrders(order()).getJSONObject(0)

        val payNowPage =
            mvc
                .perform(get(createdOrder.payNowLink()))
                .andExpect(status().isOk)
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string("Content-Security-Policy", "sandbox allow-forms"))
                .andExpect(content().string(containsString("<form method=\"get\" action=\"${createdOrder.transactionLink()}\">")))
        listOf("SUCCESSFUL_CARD", "DECLINED_CARD", "ERROR_CARD", "TIMEOUT_CARD", "BLOCKED").forEach { scenario ->
            payNowPage.andExpect(content().string(containsString("<button type=\"submit\" name=\"scenario\" value=\"$scenario\">")))
        }
    }

    @Test
    fun `payNow page is not found for an unknown order`() {
        mvc.perform(get("$ROUTE/paynow/unknown-order-id")).andExpect(status().isNotFound)
    }

    @ParameterizedTest
    @CsvSource(
        "SUCCESSFUL_CARD, ${MockGovUkPayController.SUCCESSFUL_CARD_NUMBER}",
        "DECLINED_CARD, ${MockGovUkPayController.DECLINED_CARD_NUMBER}",
        "ERROR_CARD, ${MockGovUkPayController.ERROR_CARD_NUMBER}",
        "TIMEOUT_CARD, ${MockGovUkPayController.TIMEOUT_CARD_NUMBER}",
    )
    fun `a transaction sends the chosen card's details to GOV UK Pay to authorise the order's payment`(
        scenario: String,
        cardNumber: String,
    ) {
        val createdOrder = createOrders(order()).getJSONObject(0)
        expectGovUkPayAuthorisation()
            .andExpect(MockRestRequestMatchers.headerDoesNotExist(HttpHeaders.AUTHORIZATION))
            .andExpect(MockRestRequestMatchers.content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(MockRestRequestMatchers.jsonPath("$.one_time_token").value(ONE_TIME_TOKEN))
            .andExpect(MockRestRequestMatchers.jsonPath("$.card_number").value(cardNumber))
            .andExpect(MockRestRequestMatchers.jsonPath("$.cvc").isNotEmpty)
            .andExpect(MockRestRequestMatchers.jsonPath("$.expiry_date", matchesPattern("(0[1-9]|1[0-2])/\\d{2}")))
            .andExpect(MockRestRequestMatchers.jsonPath("$.cardholder_name").value("Arthur Dent"))
            .andRespond(withNoContent())

        mvc.perform(get(createdOrder.transactionLink()).param("scenario", scenario)).andExpect(status().isOk)
    }

    @Test
    fun `the transaction page authorises GOV UK Pay with just the surname when the billing customer has no forename`() {
        val createdOrder = createOrders(order(billingCustomer = customer(forename = null))).getJSONObject(0)
        expectGovUkPayAuthorisation()
            .andExpect(MockRestRequestMatchers.jsonPath("$.cardholder_name").value("Dent"))
            .andRespond(withNoContent())

        mvc.perform(get(createdOrder.transactionLink()).param("scenario", "SUCCESSFUL_CARD")).andExpect(status().isOk)
    }

    @Test
    fun `a payment GOV UK Pay authorises is accepted and returns the agent to the return URL automatically`() {
        val createdOrder = createOrders(order()).getJSONObject(0)
        expectGovUkPayAuthorisation().andRespond(withNoContent())

        mvc
            .perform(get(createdOrder.transactionLink()).param("scenario", "SUCCESSFUL_CARD"))
            .andExpect(status().isOk)
            .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andExpect(header().string("Content-Security-Policy", "sandbox allow-forms allow-scripts"))
            .andExpect(content().string(containsString("GOV.UK Pay responded to the authorisation with HTTP 204")))
            .andExpect(content().string(containsString("<form id=\"return-form\" method=\"post\" action=\"$ESCAPED_RETURN_URL\">")))
            .andExpect(
                content().string(
                    containsString("<input type=\"hidden\" name=\"orderId\" value=\"${createdOrder.getString("id")}\">"),
                ),
            ).andExpect(content().string(containsString("<input type=\"hidden\" name=\"transactionId\" value=\"")))
            .andExpect(content().string(containsString("<input type=\"hidden\" name=\"result\" value=\"accepted\">")))
            .andExpect(content().string(containsString("<script>document.getElementById('return-form').submit()</script>")))
    }

    // The chosen card doesn't matter: the result comes from GOV.UK Pay's response
    @ParameterizedTest
    @CsvSource("402, P0010, declined", "500, P0050, error", "400, P1212, error")
    fun `a payment GOV UK Pay doesn't authorise leaves the agent to return to the merchant with a result for its response`(
        govUkPayStatus: Int,
        govUkPayErrorCode: String,
        expectedResult: String,
    ) {
        val createdOrder = createOrders(order()).getJSONObject(0)
        expectGovUkPayAuthorisation().andRespond(
            withStatus(HttpStatus.valueOf(govUkPayStatus))
                .contentType(MediaType.APPLICATION_JSON)
                .body("""{"code":"$govUkPayErrorCode","description":"Authorisation failed"}"""),
        )

        mvc
            .perform(get(createdOrder.transactionLink()).param("scenario", "SUCCESSFUL_CARD"))
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Security-Policy", "sandbox allow-forms"))
            .andExpect(
                content().string(
                    containsString("GOV.UK Pay responded to the authorisation with HTTP $govUkPayStatus ($govUkPayErrorCode)"),
                ),
            ).andExpect(content().string(containsString("<form id=\"return-form\" method=\"post\" action=\"$ESCAPED_RETURN_URL\">")))
            .andExpect(content().string(containsString("<input type=\"hidden\" name=\"result\" value=\"$expectedResult\">")))
            .andExpect(content().string(containsString("<button type=\"submit\">Return to merchant</button>")))
            .andExpect(content().string(not(containsString("<script"))))
    }

    @Test
    fun `a blocked payment isn't sent to GOV UK Pay and leaves the agent to return to the merchant`() {
        val createdOrder = createOrders(order()).getJSONObject(0)

        mvc
            .perform(get(createdOrder.transactionLink()).param("scenario", "BLOCKED"))
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Security-Policy", "sandbox allow-forms"))
            .andExpect(content().string(containsString("Encoded blocked the payment")))
            .andExpect(content().string(containsString("<input type=\"hidden\" name=\"result\" value=\"blocked\">")))
            .andExpect(content().string(containsString("<button type=\"submit\">Return to merchant</button>")))
            .andExpect(content().string(not(containsString("<script"))))
    }

    @Test
    fun `a transaction for an order without a return URL doesn't return the agent`() {
        val createdOrder = createOrders(order(payNowOptions = JSONObject())).getJSONObject(0)
        expectGovUkPayAuthorisation().andRespond(withNoContent())

        mvc
            .perform(get(createdOrder.transactionLink()).param("scenario", "SUCCESSFUL_CARD"))
            .andExpect(status().isOk)
            .andExpect(content().string(not(containsString("<form"))))
            .andExpect(content().string(not(containsString("<script"))))
    }

    @Test
    fun `revisiting a transaction shows its result again without authorising the payment again or returning automatically`() {
        val createdOrder = createOrders(order()).getJSONObject(0)
        expectGovUkPayAuthorisation().andRespond(withNoContent())
        val firstTransactionPage =
            mvc
                .perform(get(createdOrder.transactionLink()).param("scenario", "SUCCESSFUL_CARD"))
                .andReturn()
                .response.contentAsString
        val transactionId = Regex("name=\"transactionId\" value=\"([^\"]+)\"").find(firstTransactionPage)!!.groupValues[1]

        mvc
            .perform(get(createdOrder.transactionLink()).param("scenario", "DECLINED_CARD"))
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Security-Policy", "sandbox allow-forms"))
            .andExpect(content().string(containsString("This order's payment has already been processed")))
            .andExpect(content().string(containsString("<input type=\"hidden\" name=\"transactionId\" value=\"$transactionId\">")))
            .andExpect(content().string(containsString("<input type=\"hidden\" name=\"result\" value=\"accepted\">")))
            .andExpect(content().string(containsString("<button type=\"submit\">Return to merchant</button>")))
            .andExpect(content().string(not(containsString("<script"))))
    }

    @Test
    fun `a transaction is not found for an unknown order`() {
        mvc
            .perform(get("$ROUTE/paynow/unknown-order-id/transaction").param("scenario", "SUCCESSFUL_CARD"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `a transaction with an unknown scenario is rejected`() {
        val createdOrder = createOrders(order()).getJSONObject(0)

        mvc.perform(get(createdOrder.transactionLink()).param("scenario", "UNKNOWN")).andExpect(status().isBadRequest)
    }

    @Test
    fun `encodedOrderService creates a payNow order through the mock`() {
        val encodedOrderService = EncodedOrderService(EncodedClient(createEncodedRestClient()))
        val payNowOrder =
            encodedOrderService.createPayNowOrder(
                amountInPence = 6500,
                reference = REFERENCE,
                description = "Registration fee",
                govUkPayPaymentId = "gov-uk-pay-payment-id",
                oneTimeToken = "one-time-token",
                returnUrl = RETURN_URL,
                cardholderName = CardholderName("Arthur", "Dent"),
            )

        assertEquals("$BASE_URL/paynow/${payNowOrder.orderId}", payNowOrder.payNowUrl)
        mvc
            .perform(get(payNowOrder.payNowUrl))
            .andExpect(status().isOk)
            .andExpect(content().string(containsString("Reference: $REFERENCE")))
            .andExpect(content().string(containsString("Amount: GBP 65.00")))
            .andExpect(content().string(containsString("action=\"$BASE_URL/paynow/${payNowOrder.orderId}/transaction\"")))
    }

    private fun tokenRequest(
        authorization: String? = basicAuthorization("$CLIENT_ID:$CLIENT_SECRET"),
        grantType: String = "client_credentials",
        scope: String = "read write",
    ) = post("$ROUTE/auth2/oauth2/token")
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .param("grant_type", grantType)
        .param("scope", scope)
        .withAuthorization(authorization)

    private fun createOrdersRequest(
        body: String,
        authorization: String? = "Bearer ${obtainAccessToken()}",
    ) = post("$ROUTE/api/v1/orders")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .content(body)
        .withAuthorization(authorization)

    private fun createEncodedRestClient(): RestClient =
        EncodedConfig(clientRegistrationRepository, ExternalHttpClientConfig())
            .apply { apiUrl = "$BASE_URL/api/v1" }
            .createRestClient(MockMvcClientHttpRequestFactory(mvc))

    private fun MockHttpServletRequestBuilder.withAuthorization(authorization: String?) =
        if (authorization == null) this else this.header(HttpHeaders.AUTHORIZATION, authorization)

    private fun obtainAccessToken(): String {
        val response =
            mvc
                .perform(tokenRequest())
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        return JSONObject(response).getString("access_token")
    }

    private fun createOrders(vararg orders: JSONObject): JSONArray {
        val response =
            mvc
                .perform(createOrdersRequest(ordersBody(*orders)))
                .andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        return JSONArray(response)
    }

    private fun JSONObject.payNowLink() = getJSONObject("links").getString("paynow")

    private fun JSONObject.transactionLink() = "${payNowLink()}/transaction"

    private fun expectGovUkPayAuthorisation() =
        govUkPayServer
            .expect(requestTo("$GOV_UK_PAY_BASE_URL/v1/auth"))
            .andExpect(method(HttpMethod.POST))

    companion object {
        private const val ROUTE = "/local/encoded"
        private const val BASE_URL = "http://localhost$ROUTE"
        private const val GOV_UK_PAY_BASE_URL = "http://localhost/local/gov-uk-pay"
        private const val CLIENT_ID = "mock-encoded-client-id"
        private const val CLIENT_SECRET = "mock-encoded-client-secret" // pragma: allowlist secret
        private const val REFERENCE = "GOV-UK-PAY-REFERENCE"
        private const val ONE_TIME_TOKEN = "one-time-token"
        private const val RETURN_URL = "https://prsdb.example/payment/return?state=x&y=1"
        private const val ESCAPED_RETURN_URL = "https://prsdb.example/payment/return?state=x&amp;y=1"

        private val CLIENT_REGISTRATION =
            ClientRegistration
                .withRegistrationId(EncodedConfig.CLIENT_REGISTRATION_ID)
                .clientId(CLIENT_ID)
                .clientSecret(CLIENT_SECRET)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .scope("read", "write")
                .tokenUri("$BASE_URL/auth2/oauth2/token")
                .build()

        @JvmStatic
        fun invalidCreateOrdersBodies(): List<Named<String>> =
            listOf(
                named("body is not an array", order().toString()),
                named("no orders", "[]"),
                named("order is not an object", "[\"order\"]"),
                named("blank ref", ordersBody(order(ref = " "))),
                named("lower-case currency", ordersBody(order(currency = "gbp"))),
                named("zero amount", ordersBody(order(totalAmount = 0))),
                named("amount is a string", ordersBody(order(totalAmount = "65.00"))),
                named("no one-time token", ordersBody(order(oneTimeToken = null))),
                named(
                    "relative return URL",
                    ordersBody(order(payNowOptions = JSONObject().put("returnUrl", "/payment/return"))),
                ),
                named(
                    "return URL with credentials",
                    ordersBody(order(payNowOptions = JSONObject().put("returnUrl", "https://user@prsdb.example/return"))),
                ),
                named("no billing customer", ordersBody(order(billingCustomer = null))),
                named(
                    "a billing customer that isn't a customer",
                    ordersBody(order(billingCustomer = customer().put("object", "person"))),
                ),
                named("no surname", ordersBody(order(billingCustomer = customer(surname = null)))),
                named("a blank surname", ordersBody(order(billingCustomer = customer(surname = " ")))),
                named("a surname over 100 characters", ordersBody(order(billingCustomer = customer(surname = "a".repeat(101))))),
                named("a blank forename", ordersBody(order(billingCustomer = customer(forename = " ")))),
                named("a forename over 100 characters", ordersBody(order(billingCustomer = customer(forename = "a".repeat(101))))),
            )

        // JSONObject.put removes the key when the value is null, so passing null omits that field
        private fun order(
            ref: String = REFERENCE,
            currency: String = "GBP",
            totalAmount: Any = 65.00,
            oneTimeToken: String? = ONE_TIME_TOKEN,
            payNowOptions: JSONObject? = JSONObject().put("returnUrl", RETURN_URL),
            billingCustomer: JSONObject? = customer(),
        ): JSONObject =
            JSONObject()
                .put("object", "order")
                .put("ref", ref)
                .put("description", "Registration fee")
                .put("currency", currency)
                .put("totalAmount", totalAmount)
                .put(
                    "attributes",
                    JSONObject().put(
                        "govUkPay",
                        JSONObject().put("paymentId", "gov-uk-pay-payment-id").put("oneTimeToken", oneTimeToken),
                    ),
                ).put("paynow", payNowOptions)
                .put("billingCustomer", billingCustomer)

        private fun customer(
            forename: String? = "Arthur",
            surname: String? = "Dent",
        ): JSONObject = JSONObject().put("object", "customer").put("forename", forename).put("surname", surname)

        private fun ordersBody(vararg orders: JSONObject) = JSONArray(orders.toList()).toString()

        private fun basicAuthorization(credentials: String) = "Basic " + Base64.getEncoder().encodeToString(credentials.toByteArray())
    }
}
