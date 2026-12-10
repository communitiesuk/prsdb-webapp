package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PaymentSummaryFormModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator
import java.time.LocalDate
import kotlin.test.assertIs

@ExtendWith(MockitoExtension::class)
class CardholderDetailsStepConfigTests {
    @Mock
    private lateinit var mockActingAsLandlordSessionService: ActingAsLandlordSessionService

    @Mock
    private lateinit var mockState: PaymentState

    @Mock
    private lateinit var mockDependencies: PaymentDependencies

    @Mock
    private lateinit var mockPaymentHandler: PaymentHandler

    @Mock
    private lateinit var mockPaymentSummaryStep: PaymentSummaryStep

    private lateinit var stepConfig: CardholderDetailsStepConfig

    private val journeyId = "journey-123"
    private val defaultDestination = Destination.ExternalUrl("default")
    private val today = LocalDate.now(DateTimeHelper.UK_ZONE)

    @BeforeEach
    fun setUp() {
        stepConfig = CardholderDetailsStepConfig(mockActingAsLandlordSessionService)
        stepConfig.urlPath = CardholderDetailsStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        lenient().`when`(mockState.dependencies).thenReturn(mockDependencies)
        lenient().`when`(mockDependencies.paymentHandler).thenReturn(mockPaymentHandler)
        lenient().`when`(mockState.paymentSummaryStep).thenReturn(mockPaymentSummaryStep)
        lenient().`when`(mockPaymentSummaryStep.currentJourneyId).thenReturn(journeyId)
        lenient()
            .`when`(mockState.getStepData(CardholderDetailsStep.ROUTE_SEGMENT))
            .thenReturn(mapOf("firstName" to " Arthur ", "lastName" to " Dent "))
    }

    @Test
    fun `beforeAttemptingToReachStep allows a system operator acting as a landlord`() {
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(SYSTEM_OPERATOR_ID)

        assertTrue(stepConfig.beforeAttemptingToReachStep(mockState))
    }

    @Test
    fun `beforeAttemptingToReachStep stops a landlord reaching the step`() {
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)

        assertFalse(stepConfig.beforeAttemptingToReachStep(mockState))
    }

    @Test
    fun `chooseTemplate returns the cardholder details form`() {
        assertEquals("forms/cardholderDetailsForm", stepConfig.chooseTemplate(mockState))
    }

    @Test
    fun `afterStepDataIsAdded clears the cardholder name from journey state if checking the property's registration fails`() {
        // Arrange
        val exception = RuntimeException("Database unavailable")
        whenever(mockPaymentHandler.isPropertyAlreadyRegistered()).thenThrow(exception)

        // Act
        val thrown = assertThrows<RuntimeException> { stepConfig.afterStepDataIsAdded(mockState) }

        // Assert
        assertSame(exception, thrown)
        verify(mockState).clearStepData(CardholderDetailsStep.ROUTE_SEGMENT)
    }

    @Test
    fun `afterStepDataIsAdded keeps the cardholder name in journey state for creating the payment when the checks succeed`() {
        // Arrange
        whenever(mockPaymentHandler.isPropertyAlreadyRegistered()).thenReturn(false)

        // Act
        stepConfig.afterStepDataIsAdded(mockState)

        // Assert
        verify(mockState, never()).clearStepData(any())
    }

    @Test
    fun `resolveNextDestination clears the cardholder name from journey state even if the name can't be used`() {
        // Arrange
        whenever(mockState.getStepData(CardholderDetailsStep.ROUTE_SEGMENT)).thenReturn(mapOf("lastName" to "\u00A0"))

        // Act
        assertThrows<IllegalStateException> { stepConfig.resolveNextDestination(mockState, defaultDestination) }

        // Assert
        verify(mockState).clearStepData(CardholderDetailsStep.ROUTE_SEGMENT)
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @Test
    fun `resolveNextDestination creates a MOTO payment for the trimmed cardholder name and redirects to Encoded PayNow`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val quote = stubCurrentQuote()
        whenever(mockPaymentHandler.createMotoPayment(quote, CardholderName("Arthur", "Dent")))
            .thenReturn(PaymentCreationResult.NewPayment("https://paynow.example.test"))

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals("https://paynow.example.test", assertIs<Destination.ExternalUrl>(result).externalUrl)
        verify(mockPaymentHandler, never()).createPayment(any())
    }

    @Test
    fun `resolveNextDestination clears the cardholder name from journey state before creating the payment`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val quote = stubCurrentQuote()
        whenever(mockPaymentHandler.createMotoPayment(any(), any()))
            .thenReturn(PaymentCreationResult.NewPayment("https://paynow.example.test"))

        // Act
        stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        val inOrder = inOrder(mockState, mockPaymentHandler)
        inOrder.verify(mockState).clearStepData(CardholderDetailsStep.ROUTE_SEGMENT)
        inOrder.verify(mockPaymentHandler).createMotoPayment(quote, CardholderName("Arthur", "Dent"))
    }

    @Test
    fun `resolveNextDestination sends no first name when the cardholder's first name is blank`() {
        // Arrange
        whenever(mockState.getStepData(CardholderDetailsStep.ROUTE_SEGMENT)).thenReturn(mapOf("firstName" to "  ", "lastName" to "Dent"))
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val quote = stubCurrentQuote()
        whenever(mockPaymentHandler.createMotoPayment(any(), any()))
            .thenReturn(PaymentCreationResult.NewPayment("https://paynow.example.test"))

        // Act
        stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        verify(mockPaymentHandler).createMotoPayment(quote, CardholderName(null, "Dent"))
    }

    @Test
    fun `resolveNextDestination redirects to the already registered step without creating a payment`() {
        // Arrange
        val mockAlreadyRegisteredStep = mock<RequestableStep<*, *, *>>()
        whenever(mockAlreadyRegisteredStep.currentJourneyId).thenReturn(journeyId)
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(true)
        whenever(mockDependencies.alreadyRegisteredStep).thenReturn(mockAlreadyRegisteredStep)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockAlreadyRegisteredStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).clearStepData(CardholderDetailsStep.ROUTE_SEGMENT)
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @ParameterizedTest
    @MethodSource("provideStaleShownQuoteDates")
    fun `resolveNextDestination refreshes the quote and returns to the payment summary when the shown quote is stale`(
        shownQuoteDate: String?,
    ) {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today))
        stubShownQuoteDate(shownQuoteDate)
        val refreshedQuote = createQuote(today)
        whenever(mockPaymentHandler.getQuote(today)).thenReturn(refreshedQuote)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).paymentQuote = refreshedQuote
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @Test
    fun `resolveNextDestination refreshes a quote from a previous UK day and returns to the payment summary`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today.minusDays(1)))
        stubShownQuoteDate(today.toString())
        val refreshedQuote = createQuote(today)
        whenever(mockPaymentHandler.getQuote(today)).thenReturn(refreshedQuote)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).paymentQuote = refreshedQuote
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @Test
    fun `resolveNextDestination refreshes the quote and returns to the payment summary when the summary has no submitted answers`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today))
        whenever(mockPaymentSummaryStep.formModelOrNull).thenReturn(null)
        val refreshedQuote = createQuote(today)
        whenever(mockPaymentHandler.getQuote(today)).thenReturn(refreshedQuote)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).paymentQuote = refreshedQuote
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @Test
    fun `resolveNextDestination redirects to the no payment due destination without creating a payment when the quote is zero`() {
        // Arrange
        val noPaymentDueDestination = Destination.ExternalUrl("no-payment-due")
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today, amountInPence = 0))
        stubShownQuoteDate(today.toString())
        whenever(mockDependencies.noPaymentDueDestination).thenReturn(noPaymentDueDestination)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertSame(noPaymentDueDestination, result)
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @Test
    fun `resolveNextDestination returns to the payment summary when another payment was started at the same time`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val quote = stubCurrentQuote()
        whenever(mockPaymentHandler.createMotoPayment(quote, CardholderName("Arthur", "Dent")))
            .thenReturn(PaymentCreationResult.ConcurrentPaymentStarted)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
    }

    private fun stubShownQuoteDate(quoteDate: String?) {
        whenever(mockPaymentSummaryStep.formModelOrNull).thenReturn(PaymentSummaryFormModel().apply { this.quoteDate = quoteDate })
    }

    private fun stubCurrentQuote(): PropertyPaymentQuote {
        val quote = createQuote(today)
        whenever(mockState.paymentQuote).thenReturn(quote)
        stubShownQuoteDate(today.toString())
        return quote
    }

    private fun createQuote(
        quoteDate: LocalDate,
        amountInPence: Int = 1234,
    ) = PropertyPaymentQuote(
        amountInPence = amountInPence,
        quoteDate = quoteDate,
        renewalDate = LocalDate.of(2028, 3, 1),
    )

    companion object {
        private const val SYSTEM_OPERATOR_ID = "system-operator-id"

        @JvmStatic
        fun provideStaleShownQuoteDates() =
            listOf(
                Arguments.of(LocalDate.now(DateTimeHelper.UK_ZONE).minusDays(1).toString()),
                Arguments.of("not-a-date"),
                Arguments.of(null),
            )
    }
}
