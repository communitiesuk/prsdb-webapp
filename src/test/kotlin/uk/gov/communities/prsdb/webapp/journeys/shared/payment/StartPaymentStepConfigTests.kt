package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import java.time.LocalDate
import kotlin.test.assertIs

@ExtendWith(MockitoExtension::class)
class StartPaymentStepConfigTests {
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

    private lateinit var stepConfig: StartPaymentStepConfig

    private val journeyId = "journey-123"
    private val defaultDestination = Destination.ExternalUrl("default")
    private val quote =
        PropertyPaymentQuote(amountInPence = 1234, quoteDate = LocalDate.of(2027, 10, 10), renewalDate = LocalDate.of(2028, 3, 1))

    @BeforeEach
    fun setUp() {
        stepConfig = StartPaymentStepConfig(mockActingAsLandlordSessionService)
        lenient().`when`(mockState.dependencies).thenReturn(mockDependencies)
        lenient().`when`(mockDependencies.paymentHandler).thenReturn(mockPaymentHandler)
    }

    @Test
    fun `mode is ONLINE when the user is not a system operator acting as a landlord`() {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)

        // Act, Assert
        assertEquals(PaymentChannel.ONLINE, stepConfig.mode(mockState))
    }

    @Test
    fun `mode is MOTO when the user is a system operator acting as a landlord`() {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(SYSTEM_OPERATOR_ID)

        // Act, Assert
        assertEquals(PaymentChannel.MOTO, stepConfig.mode(mockState))
    }

    @Test
    fun `resolveNextDestination creates an online payment and redirects to GOV UK Pay when not acting as a landlord`() {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)
        whenever(mockState.paymentQuote).thenReturn(quote)
        whenever(mockPaymentHandler.createPayment(quote)).thenReturn(PaymentCreationResult.NewPayment("https://pay.example.test/next"))

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals("https://pay.example.test/next", assertIs<Destination.ExternalUrl>(result).externalUrl)
        verify(mockPaymentHandler, never()).createMotoPayment(any())
    }

    @Test
    fun `resolveNextDestination creates a MOTO payment and redirects to Encoded PayNow when acting as a landlord`() {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(SYSTEM_OPERATOR_ID)
        whenever(mockState.paymentQuote).thenReturn(quote)
        whenever(mockPaymentHandler.createMotoPayment(quote)).thenReturn(PaymentCreationResult.NewPayment("https://paynow.example.test"))

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals("https://paynow.example.test", assertIs<Destination.ExternalUrl>(result).externalUrl)
        verify(mockPaymentHandler, never()).createPayment(any())
    }

    @ParameterizedTest
    @MethodSource("provideSystemOperatorIdsAndCreationCalls")
    fun `resolveNextDestination returns to the payment summary when another payment was started at the same time`(
        systemOperatorId: String?,
        createPayment: (PaymentHandler, PropertyPaymentQuote) -> PaymentCreationResult,
    ) {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(systemOperatorId)
        whenever(mockState.paymentQuote).thenReturn(quote)
        whenever(createPayment(mockPaymentHandler, quote)).thenReturn(PaymentCreationResult.ConcurrentPaymentStarted)
        whenever(mockState.paymentSummaryStep).thenReturn(mockPaymentSummaryStep)
        whenever(mockPaymentSummaryStep.currentJourneyId).thenReturn(journeyId)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
    }

    @Test
    fun `resolveNextDestination throws without creating a payment when there is no quote`() {
        // Arrange
        whenever(mockState.paymentQuote).thenReturn(null)

        // Act, Assert
        assertThrows<IllegalStateException> { stepConfig.resolveNextDestination(mockState, defaultDestination) }
        verifyNoInteractions(mockPaymentHandler)
    }

    companion object {
        private const val SYSTEM_OPERATOR_ID = "system-operator-id"

        @JvmStatic
        fun provideSystemOperatorIdsAndCreationCalls() =
            listOf(
                Arguments.of(null, { handler: PaymentHandler, quote: PropertyPaymentQuote -> handler.createPayment(quote) }),
                Arguments.of(
                    SYSTEM_OPERATOR_ID,
                    { handler: PaymentHandler, quote: PropertyPaymentQuote -> handler.createMotoPayment(quote) },
                ),
            )
    }
}
