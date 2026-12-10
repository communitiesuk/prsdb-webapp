package uk.gov.communities.prsdb.webapp.local.api.controllers

import org.hamcrest.Matchers.matchesPattern
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.boot.env.YamlPropertySourceLoader
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.core.env.Profiles
import org.springframework.core.io.ClassPathResource
import org.springframework.http.MediaType
import org.springframework.mock.env.MockEnvironment
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.local.api.InMemoryMockServiceStateStore
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPaymentData.Companion.createPayment
import java.time.Duration
import java.time.Instant
import java.util.Optional
import kotlin.test.assertEquals

class MockGovUkPayControllerTests {
    private lateinit var mvc: MockMvc
    private val objectMapper = ObjectMapper()
    private val mockPaymentRepository: PaymentRepository = mock()
    private val stateStore = InMemoryMockServiceStateStore()

    @BeforeEach
    fun setup() {
        mvc = createMvc()
    }

    private fun createMvc(
        cardEntryDelaySeconds: Long = 0,
        failingCallsFromCapture: Int = 0,
        failingCaptureTakesPayment: Boolean = true,
        mockBaseUrl: String = "http://localhost:8080/local/gov-uk-pay",
        motoApiKey: String = MOTO_API_KEY,
    ) = MockMvcBuilders
        .standaloneSetup(
            MockGovUkPayController(
                mockBaseUrl,
                cardEntryDelaySeconds,
                failingCallsFromCapture,
                failingCaptureTakesPayment,
                motoApiKey,
                objectMapper,
                mockPaymentRepository,
                stateStore,
            ),
        ).build()

    private fun createBody(
        amount: Int = 12000,
        reference: String = "REF-123",
        returnUrl: String = "https://service.example/completed",
        delayedCapture: Boolean = true,
    ) = """
        {"amount":$amount,"reference":"$reference","description":"Registration fee",
         "return_url":"$returnUrl","delayed_capture":$delayedCapture,"email":"a@b.com"}
        """.trimIndent()

    private fun createPaymentAndGetId(delayedCapture: Boolean = true): String {
        val response =
            mvc
                .perform(
                    post("/local/gov-uk-pay/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(delayedCapture = delayedCapture)),
                ).andReturn()
                .response.contentAsString
        return objectMapper.readTree(response).get("payment_id").asText()
    }

    private fun createCapturablePaymentAndGetId(): String {
        val paymentId = createPaymentAndGetId(delayedCapture = true)
        mvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))
        return paymentId
    }

    private fun createMotoBody() =
        """
        {"amount":12000,"reference":"REF-123","description":"Registration fee",
         "authorisation_mode":"moto_api","delayed_capture":true}
        """.trimIndent()

    private fun createMotoPaymentAndGetIdAndToken(): Pair<String, String> {
        val response =
            mvc
                .perform(
                    post("/local/gov-uk-pay/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createMotoBody()),
                ).andReturn()
                .response.contentAsString
        val json = objectMapper.readTree(response)
        return json.get("payment_id").asText() to json.at("/_links/auth_url_post/params/one_time_token").asText()
    }

    private fun authBody(
        oneTimeToken: String,
        cardNumber: String = "4444333322221111",
    ) = """
        {"one_time_token":"$oneTimeToken","card_number":"$cardNumber","cvc":"123","expiry_date":"02/30",
         "cardholder_name":"Mycroft Holmes"}
        """.trimIndent()

    private fun authorise(body: String) =
        mvc.perform(post("/local/gov-uk-pay/v1/auth").contentType(MediaType.APPLICATION_JSON).content(body))

    @Test
    fun `creating a payment returns 201 with created state and a next_url`() {
        mvc
            .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(createBody()))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.amount").value(12000))
            .andExpect(jsonPath("$.reference").value("REF-123"))
            .andExpect(jsonPath("$.state.status").value("created"))
            .andExpect(jsonPath("$.state.finished").value(false))
            .andExpect(jsonPath("$.delayed_capture").value(true))
            .andExpect(jsonPath("$.payment_id", matchesPattern("[a-z0-9]{26}")))
            .andExpect(jsonPath("$._links.self.href", startsWith("http://localhost:8080/local/gov-uk-pay/v1/payments/")))
            .andExpect(
                jsonPath("$._links.next_url.href", startsWith("http://localhost:8080/local/gov-uk-pay/mock-card-page/")),
            )
    }

    @Test
    fun `payment card link uses the configured app-hosted mock origin`() {
        mvc = createMvc(mockBaseUrl = "https://nft.example.test/local/gov-uk-pay")

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(createBody()))
            .andExpect(status().isCreated)
            .andExpect(
                jsonPath("$._links.next_url.href", startsWith("https://nft.example.test/local/gov-uk-pay/mock-card-page/")),
            )
    }

    @Test
    fun `payment mock is limited to local or non-production NFT performance profiles`() {
        for ((profiles, enabled) in listOf(
            arrayOf("local") to true,
            arrayOf("nft") to false,
            arrayOf("performance-test") to false,
            arrayOf("nft", "performance-test") to true,
            arrayOf("nft", "performance-test", "production") to false,
        )) {
            AnnotationConfigApplicationContext().use { context ->
                val environment = MockEnvironment()
                environment.setActiveProfiles(*profiles)
                environment.setProperty("server.port", "8080")
                environment.setProperty("gov-uk-pay.mock-card-entry-delay-seconds", "0")
                environment.setProperty("gov-uk-pay.mock-failing-calls-from-capture", "0")
                environment.setProperty("gov-uk-pay.mock-failing-capture-takes-payment", "true")
                environment.setProperty("gov-uk-pay.mock-base-url", "http://localhost:8080/local/gov-uk-pay")
                environment.setProperty("gov-uk-pay.moto-api-key", MOTO_API_KEY)
                context.setEnvironment(environment)
                context.beanFactory.registerSingleton("objectMapper", objectMapper)
                context.beanFactory.registerSingleton("paymentRepository", mockPaymentRepository)
                context.beanFactory.registerSingleton("mockServiceStateStore", stateStore)
                context.register(MockGovUkPayController::class.java)
                context.refresh()
                assertEquals(enabled, context.getBeansOfType(MockGovUkPayController::class.java).isNotEmpty())
            }
        }
    }

    @Test
    fun `performance payment configuration is limited to non-production local and NFT runs`() {
        val source =
            YamlPropertySourceLoader()
                .load("performance-test", ClassPathResource("application-performance-test.yml"))
                .single { it.getProperty("gov-uk-pay.api-key") == "performance-test" }
        val activation = Profiles.of(source.getProperty("spring.config.activate.on-profile") as String)

        for ((profiles, enabled) in listOf(
            arrayOf("performance-test") to false,
            arrayOf("integration", "performance-test") to false,
            arrayOf("production", "performance-test") to false,
            arrayOf("nft") to false,
            arrayOf("local", "performance-test") to true,
            arrayOf("nft", "performance-test") to true,
            arrayOf("nft", "performance-test", "production") to false,
        )) {
            val environment = MockEnvironment()
            environment.setActiveProfiles(*profiles)
            assertEquals(enabled, environment.acceptsProfiles(activation), "Unexpected payment configuration activation")
        }
    }

    @Test
    fun `a payment can move between app tasks that share the state store`() {
        val creatingTask = mvc
        val cardPageTask = createMvc()
        val serviceTask = createMvc()
        val paymentId = createPaymentAndGetId(delayedCapture = true)

        cardPageTask.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId")).andExpect(status().isFound)
        serviceTask
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.state.status").value("capturable"))
        serviceTask.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture")).andExpect(status().isNoContent)
        creatingTask
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("success"))
    }

    @Test
    fun `a moto_api payment can be authorised on another app task and its token used only once`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()
        val otherTask = createMvc()

        otherTask
            .perform(post("/local/gov-uk-pay/v1/auth").contentType(MediaType.APPLICATION_JSON).content(authBody(oneTimeToken)))
            .andExpect(status().isNoContent)
        authorise(authBody(oneTimeToken))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("P1212"))
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("capturable"))
    }

    @Test
    fun `payments are stored under cluster safe keys that expire`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        val paymentKey = "prsdb:mock-gov-uk-pay:payment:{$paymentId}"
        val chargeTokenKey = "prsdb:mock-gov-uk-pay:charge-token:{$oneTimeToken}"
        assertEquals(setOf(paymentKey, chargeTokenKey), stateStore.keys)
        assertEquals(Duration.ofHours(24), stateStore.ttl(paymentKey))
        assertEquals(Duration.ofHours(24), stateStore.ttl(chargeTokenKey))
    }

    @Test
    fun `payment ids that are not cluster safe key parts are not found`() {
        mvc.perform(get("/local/gov-uk-pay/v1/payments/a}b")).andExpect(status().isNotFound)
        assertEquals(emptySet(), stateStore.keys)
    }

    @Test
    fun `creating a payment with a non-positive amount returns 422 with an error body`() {
        mvc
            .perform(
                post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(createBody(amount = 0)),
            ).andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.code").value("P0102"))
    }

    @Test
    fun `creating a payment without a description returns 422 with an error body`() {
        mvc
            .perform(
                post("/local/gov-uk-pay/v1/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"amount":100,"reference":"R","return_url":"https://x"}"""),
            ).andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.code").value("P0101"))
    }

    @Test
    fun `creating a moto_api payment without a return_url returns 201 with a one-time token and no next_url`() {
        mvc
            .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(createMotoBody()))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.state.status").value("created"))
            .andExpect(jsonPath("$.authorisation_mode").value("moto_api"))
            .andExpect(jsonPath("$.return_url").doesNotExist())
            .andExpect(jsonPath("$._links.next_url").doesNotExist())
            .andExpect(jsonPath("$._links.auth_url_post.href").value("http://localhost:8080/local/gov-uk-pay/v1/auth"))
            .andExpect(jsonPath("$._links.auth_url_post.method").value("POST"))
            .andExpect(jsonPath("$._links.auth_url_post.params.one_time_token", matchesPattern("[0-9a-f-]{36}")))
    }

    @Test
    fun `creating a web payment without a return_url returns 422 with an error body`() {
        mvc
            .perform(
                post("/local/gov-uk-pay/v1/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"amount":100,"reference":"R","description":"D"}"""),
            ).andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.code").value("P0101"))
    }

    @Test
    fun `authorising a moto_api payment with its one-time token returns 204 and moves it to capturable`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        authorise(authBody(oneTimeToken)).andExpect(status().isNoContent)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("capturable"))
            .andExpect(jsonPath("$.card_details.cardholder_name").value("Mycroft Holmes"))
            .andExpect(jsonPath("$._links.auth_url_post").doesNotExist())
            .andExpect(jsonPath("$._links.capture.method").value("POST"))
    }

    @Test
    fun `authorising with a declined card number returns 402 and fails the payment`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        authorise(authBody(oneTimeToken, cardNumber = "4000000000000002"))
            .andExpect(status().isPaymentRequired)
            .andExpect(jsonPath("$.code").value("P0010"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("failed"))
    }

    @Test
    fun `authorising with the error card number returns 500 with P0050 and moves the payment to error`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        authorise(authBody(oneTimeToken, cardNumber = MockGovUkPayController.ERROR_CARD_NUMBER))
            .andExpect(status().isInternalServerError)
            .andExpect(jsonPath("$.code").value("P0050"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("error"))
    }

    @Test
    fun `authorising with the timeout card number returns 500 with P0050 and leaves the payment in progress`() {
        mvc = createMvc(cardEntryDelaySeconds = 3600)
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        authorise(authBody(oneTimeToken, cardNumber = MockGovUkPayController.TIMEOUT_CARD_NUMBER))
            .andExpect(status().isInternalServerError)
            .andExpect(jsonPath("$.code").value("P0050"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("created"))
    }

    @Test
    fun `a payment authorised with the timeout card number moves to capturable once the card entry delay has passed`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        authorise(authBody(oneTimeToken, cardNumber = MockGovUkPayController.TIMEOUT_CARD_NUMBER))
            .andExpect(status().isInternalServerError)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("capturable"))
    }

    @Test
    fun `authorising with a one-time token that has already been used returns 400 with P1212`() {
        val (_, oneTimeToken) = createMotoPaymentAndGetIdAndToken()
        authorise(authBody(oneTimeToken)).andExpect(status().isNoContent)

        authorise(authBody(oneTimeToken))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("P1212"))
    }

    @Test
    fun `authorising a cancelled moto_api payment returns 400 with P1212 and leaves it cancelled`() {
        val (paymentId, oneTimeToken) = createMotoPaymentAndGetIdAndToken()
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/cancel")).andExpect(status().isNoContent)

        authorise(authBody(oneTimeToken))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("P1212"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("cancelled"))
    }

    @Test
    fun `authorising with an unknown one-time token returns 400 with P1211`() {
        authorise(authBody("not-a-real-token"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("P1211"))
    }

    @Test
    fun `the one-time token of a web payment can't be used to authorise it`() {
        val createResponse =
            mvc
                .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(createBody()))
                .andReturn()
                .response.contentAsString
        val chargeToken = objectMapper.readTree(createResponse).at("/_links/next_url_post/params/chargeTokenId").asText()

        authorise(authBody(chargeToken))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("P1211"))
    }

    @Test
    fun `authorising without a card detail returns 422 with P0101`() {
        val (_, oneTimeToken) = createMotoPaymentAndGetIdAndToken()

        authorise("""{"one_time_token":"$oneTimeToken","card_number":"4444333322221111","cvc":"123","expiry_date":"02/30"}""")
            .andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.code").value("P0101"))
    }

    @Test
    fun `visiting the mock card page moves a delayed payment to capturable and redirects to the return url`() {
        val paymentId = createPaymentAndGetId(delayedCapture = true)

        mvc
            .perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))
            .andExpect(status().is3xxRedirection)
            .andExpect(header().string("Location", "https://service.example/completed"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("capturable"))
    }

    @Test
    fun `visiting the mock card page leaves the payment in progress while the card entry delay is running`() {
        mvc = createMvc(cardEntryDelaySeconds = 3600)
        val paymentId = createPaymentAndGetId(delayedCapture = true)

        mvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("created"))
    }

    @Test
    fun `visiting the mock card page for an unknown payment returns 404`() {
        mvc.perform(get("/local/gov-uk-pay/mock-card-page/unknownpaymentid00000000000")).andExpect(status().isNotFound)
    }

    @Test
    fun `getting a known payment returns 200 with its details`() {
        val paymentId = createPaymentAndGetId()

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.payment_id").value(paymentId))
            .andExpect(jsonPath("$.state.status").value("created"))
            .andExpect(jsonPath("$.reference").value("REF-123"))
    }

    @Test
    fun `getting an unknown payment returns 404 with an error body`() {
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/unknownpaymentid00000000000"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("P0200"))
    }

    @Test
    fun `capturing a capturable payment returns 204 and moves it to success`() {
        val paymentId = createPaymentAndGetId(delayedCapture = true)
        mvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))
            .andExpect(status().isNoContent)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("success"))
            .andExpect(jsonPath("$.state.finished").value(true))
    }

    @Test
    fun `capturing a payment that is not capturable returns 409`() {
        val paymentId = createPaymentAndGetId(delayedCapture = true)

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("P1003"))
    }

    @Test
    fun `capturing an already captured payment returns 204`() {
        val paymentId = createCapturablePaymentAndGetId()
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))
            .andExpect(status().isNoContent)
    }

    @Test
    fun `capturing an unknown payment returns 404`() {
        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/unknownpaymentid00000000000/capture"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `cancelling a non-finished payment returns 204 and moves it to cancelled`() {
        val paymentId = createPaymentAndGetId()

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$paymentId/cancel"))
            .andExpect(status().isNoContent)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("cancelled"))
            .andExpect(jsonPath("$.state.finished").value(true))
            .andExpect(jsonPath("$.state.code").value("P0040"))
            .andExpect(jsonPath("$.state.message").value("Payment was cancelled by your service"))
            .andExpect(jsonPath("$.refund_summary.status").value("unavailable"))
            .andExpect(jsonPath("$.refund_summary.amount_available").value(0))
    }

    @Test
    fun `cancelling an already finished payment returns 400`() {
        val paymentId = createPaymentAndGetId(delayedCapture = true)
        mvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$paymentId/cancel"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("P0501"))
    }

    @Test
    fun `cancelling an unknown payment returns 404`() {
        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/unknownpaymentid00000000000/cancel"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `a failing capture returns 503 but still takes the payment when set to`() {
        mvc = createMvc(failingCallsFromCapture = 1, failingCaptureTakesPayment = true)
        val paymentId = createCapturablePaymentAndGetId()

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))
            .andExpect(status().isServiceUnavailable)
            .andExpect(jsonPath("$.code").value("P0999"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("success"))
    }

    @Test
    fun `a failing capture returns 503 without taking the payment when set not to`() {
        mvc = createMvc(failingCallsFromCapture = 1, failingCaptureTakesPayment = false)
        val paymentId = createCapturablePaymentAndGetId()

        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture")).andExpect(status().isServiceUnavailable)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.state.status").value("capturable"))
    }

    @Test
    fun `a payment's calls fail from its first capture for the configured number of failing calls`() {
        mvc = createMvc(failingCallsFromCapture = 3, failingCaptureTakesPayment = false)
        val paymentId = createCapturablePaymentAndGetId()
        mvc.perform(get("/local/gov-uk-pay/v1/payments/$paymentId")).andExpect(status().isOk)

        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture")).andExpect(status().isServiceUnavailable)
        mvc.perform(get("/local/gov-uk-pay/v1/payments/$paymentId")).andExpect(status().isServiceUnavailable)
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/cancel")).andExpect(status().isServiceUnavailable)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.state.status").value("capturable"))
    }

    @Test
    fun `failing calls only affect the payment being captured`() {
        mvc = createMvc(failingCallsFromCapture = 2, failingCaptureTakesPayment = false)
        val paymentId = createCapturablePaymentAndGetId()
        val otherPaymentId = createCapturablePaymentAndGetId()

        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture")).andExpect(status().isServiceUnavailable)

        mvc.perform(get("/local/gov-uk-pay/v1/payments/$otherPaymentId")).andExpect(status().isOk)
    }

    @Test
    fun `a created payment includes the standard response fields and full links`() {
        mvc
            .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(createBody()))
            .andExpect(jsonPath("$.payment_provider").value("sandbox"))
            .andExpect(jsonPath("$.email").value("a@b.com"))
            .andExpect(jsonPath("$._links.next_url_post.params.chargeTokenId").isNotEmpty)
            .andExpect(jsonPath("$._links.events.href", startsWith("http://localhost:8080/local/gov-uk-pay/v1/payments/")))
            .andExpect(jsonPath("$._links.refunds.href", startsWith("http://localhost:8080/local/gov-uk-pay/v1/payments/")))
            .andExpect(jsonPath("$._links.cancel.method").value("POST"))
            .andExpect(jsonPath("$.language").value("en"))
            .andExpect(jsonPath("$.moto").value(false))
            .andExpect(jsonPath("$.authorisation_mode").value("web"))
            .andExpect(jsonPath("$.state.code").doesNotExist())
            .andExpect(jsonPath("$.refund_summary.status").value("pending"))
            .andExpect(jsonPath("$.refund_summary.amount_available").value(12000))
            .andExpect(jsonPath("$.refund_summary.amount_submitted").value(0))
            .andExpect(jsonPath("$.settlement_summary").isMap)
            .andExpect(jsonPath("$.settlement_summary.capture_submit_time").doesNotExist())
            .andExpect(jsonPath("$.card_details").doesNotExist())
            .andExpect(jsonPath("$.provider_id").doesNotExist())
    }

    @Test
    fun `language, moto and authorisation mode supplied on creation are echoed back in the payment details`() {
        val body =
            """
            {"amount":100,"reference":"R","description":"D","return_url":"https://x",
             "language":"cy","moto":true,"authorisation_mode":"web"}
            """.trimIndent()

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(jsonPath("$.language").value("cy"))
            .andExpect(jsonPath("$.moto").value(true))
            .andExpect(jsonPath("$.authorisation_mode").value("web"))
    }

    @Test
    fun `metadata supplied on creation is echoed back in the payment details`() {
        val body =
            """
            {"amount":100,"reference":"R","description":"D","return_url":"https://x",
             "metadata":{"ledger_code":"AB100","invoice":42}}
            """.trimIndent()

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(jsonPath("$.metadata.ledger_code").value("AB100"))
            .andExpect(jsonPath("$.metadata.invoice").value(42))
    }

    @Test
    fun `a captured payment exposes card details, provider id and authorisation mode`() {
        val paymentId = createPaymentAndGetId(delayedCapture = true)
        mvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$.card_details.card_brand").value("Visa"))
            .andExpect(jsonPath("$.card_details.last_digits_card_number").value("1234"))
            .andExpect(jsonPath("$.card_details.billing_address.country").value("GB"))
            .andExpect(jsonPath("$.provider_id").isNotEmpty)
            .andExpect(jsonPath("$.authorisation_mode").value("web"))
            .andExpect(jsonPath("$.refund_summary.status").value("available"))
            .andExpect(jsonPath("$.refund_summary.amount_available").value(12000))
            .andExpect(jsonPath("$.settlement_summary.capture_submit_time").isNotEmpty)
            .andExpect(jsonPath("$.settlement_summary.captured_date", matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
            .andExpect(jsonPath("$._links.next_url").doesNotExist())
            .andExpect(jsonPath("$._links.cancel").doesNotExist())
    }

    @Test
    fun `a capturable payment exposes capture and cancel links but not next_url`() {
        val paymentId = createPaymentAndGetId(delayedCapture = true)
        mvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId"))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$paymentId"))
            .andExpect(jsonPath("$._links.capture.method").value("POST"))
            .andExpect(jsonPath("$._links.cancel.method").value("POST"))
            .andExpect(jsonPath("$._links.next_url").doesNotExist())
    }

    @ParameterizedTest
    @CsvSource(
        "CREATED, created, false",
        "CAPTURABLE, capturable, false",
        "SUCCEEDED, success, true",
        "FAILED, failed, true",
        "CANCELLED, cancelled, true",
        "CANCELLING, cancelled, true",
        "MANUAL_INTERVENTION, success, true",
    )
    fun `getting a payment created before the mock started returns it with its status from the database`(
        savedStatus: PaymentStatus,
        expectedStatus: String,
        expectedFinished: Boolean,
    ) {
        whenever(mockPaymentRepository.findById(SAVED_PAYMENT_ID)).thenReturn(Optional.of(createSavedPayment(savedStatus)))

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.payment_id").value(SAVED_PAYMENT_ID))
            .andExpect(jsonPath("$.amount").value(2000))
            .andExpect(jsonPath("$.reference").value("saved-reference"))
            .andExpect(jsonPath("$.created_date").value("2025-01-15T10:00:00Z"))
            .andExpect(jsonPath("$.delayed_capture").value(true))
            .andExpect(jsonPath("$.state.status").value(expectedStatus))
            .andExpect(jsonPath("$.state.finished").value(expectedFinished))
    }

    @Test
    fun `cancelling a payment created before the mock started moves it to cancelled`() {
        whenever(mockPaymentRepository.findById(SAVED_PAYMENT_ID))
            .thenReturn(Optional.of(createSavedPayment(PaymentStatus.CAPTURABLE)))

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID/cancel"))
            .andExpect(status().isNoContent)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID"))
            .andExpect(jsonPath("$.state.status").value("cancelled"))
    }

    @Test
    fun `another app task sees a change to a payment created before the mock started rather than its database status`() {
        whenever(mockPaymentRepository.findById(SAVED_PAYMENT_ID))
            .thenReturn(Optional.of(createSavedPayment(PaymentStatus.CAPTURABLE)))

        mvc.perform(post("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID/cancel")).andExpect(status().isNoContent)

        createMvc()
            .perform(get("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID"))
            .andExpect(jsonPath("$.state.status").value("cancelled"))
    }

    @Test
    fun `capturing a capturable payment created before the mock started moves it to success`() {
        whenever(mockPaymentRepository.findById(SAVED_PAYMENT_ID))
            .thenReturn(Optional.of(createSavedPayment(PaymentStatus.CAPTURABLE)))

        mvc
            .perform(post("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID/capture"))
            .andExpect(status().isNoContent)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID"))
            .andExpect(jsonPath("$.state.status").value("success"))
    }

    @Test
    fun `searching payments returns the total of successful Visa payments created in the date range for the online account`() {
        // Arrange
        val capturedPaymentId = createCapturablePaymentAndGetId()
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$capturedPaymentId/capture"))
        createPaymentAndGetId()

        // Act, Assert
        mvc
            .perform(
                get("/local/gov-uk-pay/v1/payments")
                    .header("Authorization", "Bearer online-api-key")
                    .param("state", "success")
                    .param("card_brand", "visa")
                    .param("from_date", "2000-01-01T00:00:00Z")
                    .param("to_date", "2100-01-01T00:00:00Z")
                    .param("display_size", "1"),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.count").value(1))
            .andExpect(jsonPath("$.results[0].payment_id").value(capturedPaymentId))
    }

    @Test
    fun `searching payments counts no payments created outside the date range or paid with another card brand`() {
        // Arrange
        val capturedPaymentId = createCapturablePaymentAndGetId()
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$capturedPaymentId/capture"))

        // Act, Assert
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments").param("state", "success").param("card_brand", "master-card"))
            .andExpect(jsonPath("$.total").value(0))
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments").param("state", "success").param("to_date", "2000-01-01T00:00:00Z"))
            .andExpect(jsonPath("$.total").value(0))
    }

    @Test
    fun `searching payments returns links to the current, first, last and next pages with the search parameters`() {
        // Arrange
        repeat(2) {
            val capturedPaymentId = createCapturablePaymentAndGetId()
            mvc.perform(post("/local/gov-uk-pay/v1/payments/$capturedPaymentId/capture"))
        }

        // Act, Assert
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments").param("state", "success").param("display_size", "1"))
            .andExpect(jsonPath("$.total").value(2))
            .andExpect(
                jsonPath("$._links.self.href")
                    .value("http://localhost:8080/local/gov-uk-pay/v1/payments?state=success&display_size=1&page=1"),
            ).andExpect(jsonPath("$._links.first_page.href").value(matchesPattern(".*\\?state=success&display_size=1&page=1$")))
            .andExpect(jsonPath("$._links.last_page.href").value(matchesPattern(".*&page=2$")))
            .andExpect(jsonPath("$._links.next_page.href").value(matchesPattern(".*&page=2$")))
            .andExpect(jsonPath("$._links.prev_page").doesNotExist())
    }

    @Test
    fun `searching payments with the MOTO API key only counts MOTO payments, including saved ones the mock has looked up`() {
        // Arrange
        val onlinePaymentId = createCapturablePaymentAndGetId()
        mvc.perform(post("/local/gov-uk-pay/v1/payments/$onlinePaymentId/capture"))
        whenever(mockPaymentRepository.findById(SAVED_PAYMENT_ID)).thenReturn(
            Optional.of(createPayment(paymentId = SAVED_PAYMENT_ID, status = PaymentStatus.SUCCEEDED, isMoto = true)),
        )
        mvc.perform(get("/local/gov-uk-pay/v1/payments/$SAVED_PAYMENT_ID"))

        // Act, Assert
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments").header("Authorization", "Bearer $MOTO_API_KEY").param("state", "success"))
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.results[0].payment_id").value(SAVED_PAYMENT_ID))
    }

    @Test
    fun `searching payments does not load saved payments the mock has not looked up`() {
        mvc
            .perform(get("/local/gov-uk-pay/v1/payments").param("state", "success"))
            .andExpect(jsonPath("$.total").value(0))

        verify(mockPaymentRepository, never()).findAll()
    }

    @Test
    fun `search sees shared payment updates but only indexes payments known to this controller`() {
        val paymentId = createPaymentAndGetId()
        val otherMvc = createMvc()

        otherMvc
            .perform(get("/local/gov-uk-pay/v1/payments"))
            .andExpect(jsonPath("$.total").value(0))
        otherMvc.perform(get("/local/gov-uk-pay/mock-card-page/$paymentId")).andExpect(status().isFound)
        otherMvc.perform(post("/local/gov-uk-pay/v1/payments/$paymentId/capture")).andExpect(status().isNoContent)

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments").param("state", "success"))
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.results[0].payment_id").value(paymentId))
        otherMvc
            .perform(get("/local/gov-uk-pay/v1/payments").param("state", "success"))
            .andExpect(jsonPath("$.total").value(1))
    }

    @Test
    fun `search omits expired shared payments without restoring them from the database`() {
        val paymentId = createPaymentAndGetId()
        stateStore.take("prsdb:mock-gov-uk-pay:payment:{$paymentId}")

        mvc
            .perform(get("/local/gov-uk-pay/v1/payments"))
            .andExpect(jsonPath("$.total").value(0))
        verify(mockPaymentRepository, never()).findById(paymentId)
    }

    private fun createSavedPayment(status: PaymentStatus) =
        createPayment(
            paymentId = SAVED_PAYMENT_ID,
            amountInPence = 2000,
            reference = "saved-reference",
            paymentCreatedAt = Instant.parse("2025-01-15T10:00:00Z"),
            status = status,
        )

    companion object {
        private const val SAVED_PAYMENT_ID = "saved-payment"
        private const val MOTO_API_KEY = "moto-api-key" // pragma: allowlist secret
    }
}
