package uk.gov.communities.prsdb.webapp.journeys.shared.payment

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.PaymentState
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.services.PaymentService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.test.assertIs

@ExtendWith(MockitoExtension::class)
class PaymentSummaryStepConfigTests {
    @Mock
    private lateinit var mockPaymentService: PaymentService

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

    private lateinit var stepConfig: PaymentSummaryStepConfig

    private val journeyId = "journey-123"
    private val defaultDestination = Destination.ExternalUrl("default")
    private val noPaymentDueDestination = Destination.ExternalUrl("no-payment-due")
    private val today = LocalDate.now(DateTimeHelper.UK_ZONE)
    private val paymentContentKeys = PaymentContentKeys("summary.inset", "failed.outcome", "notCompleted.outcome", "notCompleted.whatToDo")

    @BeforeEach
    fun setUp() {
        stepConfig = PaymentSummaryStepConfig(mockPaymentService, mockActingAsLandlordSessionService)
        stepConfig.urlPath = PaymentSummaryStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        lenient().`when`(mockState.dependencies).thenReturn(mockDependencies)
        lenient().`when`(mockDependencies.paymentHandler).thenReturn(mockPaymentHandler)
        lenient().`when`(mockDependencies.paymentContentKeys).thenReturn(paymentContentKeys)
    }

    @Test
    fun `getStepSpecificContent stores a newly calculated quote in journey state`() {
        // Arrange
        val quote = createQuote(today)
        stubSummaryContent(quote, firstChargeableDate = LocalDate.of(2027, 1, 1))

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        verify(mockState).paymentQuote = quote
        assertEquals("£20", content["annualFee"])
        assertEquals("1 January 2027", content["firstChargeableDate"])
        assertEquals(today.toString(), content["quoteDate"])
        assertEquals(
            listOf(
                SummaryListRowViewModel("payment.summary.summaryList.address", listOf("1 Example Road", "EG1 2AB", "England")),
                SummaryListRowViewModel("payment.summary.summaryList.payment", "£12.34"),
                SummaryListRowViewModel(
                    "payment.summary.summaryList.paymentDate",
                    today.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)),
                ),
                SummaryListRowViewModel("payment.summary.summaryList.renewalDate", "1 March 2028"),
            ),
            content["summaryListRows"],
        )
    }

    @Test
    fun `getStepSpecificContent flags the pre-gratis period when the first chargeable date is after the quote date`() {
        // Arrange
        stubSummaryContent(createQuote(today), firstChargeableDate = today.plusDays(1))

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals(true, content["isPreGratisPeriod"])
    }

    @Test
    fun `getStepSpecificContent does not flag the pre-gratis period when charging starts on the quote date`() {
        // Arrange
        stubSummaryContent(createQuote(today), firstChargeableDate = today)

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals(false, content["isPreGratisPeriod"])
    }

    @Test
    fun `getStepSpecificContent includes the summary inset text from the journey`() {
        // Arrange
        stubSummaryContent(createQuote(today), firstChargeableDate = today)

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals("summary.inset", content["summaryInsetText"])
    }

    @Test
    fun `getStepSpecificContent shows a go to payment button to a landlord`() {
        // Arrange
        stubSummaryContent(createQuote(today), firstChargeableDate = today)
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals("payment.summary.button", content["submitButtonText"])
    }

    @Test
    fun `getStepSpecificContent shows a continue button to a system operator acting as a landlord`() {
        // Arrange
        stubSummaryContent(createQuote(today), firstChargeableDate = today)
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(SYSTEM_OPERATOR_ID)

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals("forms.buttons.continue", content["submitButtonText"])
    }

    @Test
    fun `getStepSpecificContent uses the chargeable period start date for the first chargeable date`() {
        // Arrange
        val chargeablePeriodStartDate = today.plusDays(30)
        val quote = createQuote(today).copy(chargeablePeriodStartDate = chargeablePeriodStartDate)
        whenever(mockPaymentHandler.getQuote(any())).thenReturn(quote)
        whenever(mockPaymentService.getAnnualFeeInPence()).thenReturn(2000)
        whenever(mockPaymentService.getFirstChargeableDate(chargeablePeriodStartDate)).thenReturn(chargeablePeriodStartDate)
        whenever(mockDependencies.paymentSummaryAddressLines).thenReturn(listOf("1 Example Road"))

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals(false, content["isPreGratisPeriod"])
        assertEquals(
            chargeablePeriodStartDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)),
            content["firstChargeableDate"],
        )
    }

    @Test
    fun `chooseTemplate selects the payment summary template`() {
        assertEquals("forms/paymentSummary", stepConfig.chooseTemplate(mockState))
    }

    @Test
    fun `resolveChosenTemplate redirects to the no payment due destination when the quote is zero`() {
        // Arrange
        whenever(mockState.paymentQuote).thenReturn(createQuote(today, amountInPence = 0))
        whenever(mockDependencies.noPaymentDueDestination).thenReturn(noPaymentDueDestination)

        // Act
        val result = stepConfig.resolveChosenTemplate(mockState, PAYMENT_SUMMARY_TEMPLATE)

        // Assert
        assertSame(noPaymentDueDestination, result)
    }

    @Test
    fun `resolveChosenTemplate shows the payment summary for a zero quote if the journey doesn't skip payment when nothing is due`() {
        // Arrange
        whenever(mockState.paymentQuote).thenReturn(createQuote(today, amountInPence = 0))
        whenever(mockDependencies.noPaymentDueDestination).thenReturn(null)

        // Act
        val result = stepConfig.resolveChosenTemplate(mockState, PAYMENT_SUMMARY_TEMPLATE)

        // Assert
        assertEquals(PAYMENT_SUMMARY_TEMPLATE, assertIs<Destination.Template>(result).templateName)
    }

    @Test
    fun `resolveChosenTemplate returns the payment summary template when the quote is not zero`() {
        // Arrange
        whenever(mockState.paymentQuote).thenReturn(createQuote(today))

        // Act
        val result = stepConfig.resolveChosenTemplate(mockState, PAYMENT_SUMMARY_TEMPLATE)

        // Assert
        assertEquals(PAYMENT_SUMMARY_TEMPLATE, assertIs<Destination.Template>(result).templateName)
        verify(mockDependencies, never()).noPaymentDueDestination
    }

    @Test
    fun `afterStepDataIsAdded clears the previous payment outcome and reference`() {
        // Arrange
        whenever(mockPaymentHandler.isPropertyAlreadyRegistered()).thenReturn(false)

        // Act
        stepConfig.afterStepDataIsAdded(mockState)

        // Assert
        verify(mockState).paymentOutcome = null
        verify(mockState).paymentReference = null
    }

    @Test
    fun `afterStepDataIsAdded marks the property as already registered when the address has been registered since the journey started`() {
        // Arrange
        whenever(mockPaymentHandler.isPropertyAlreadyRegistered()).thenReturn(true)

        // Act
        stepConfig.afterStepDataIsAdded(mockState)

        // Assert
        verify(mockDependencies).isPropertyAlreadyRegistered = true
    }

    @Test
    fun `afterStepDataIsAdded does not mark the property as already registered when the address is still available`() {
        // Arrange
        whenever(mockPaymentHandler.isPropertyAlreadyRegistered()).thenReturn(false)

        // Act
        stepConfig.afterStepDataIsAdded(mockState)

        // Assert
        verify(mockDependencies, never()).isPropertyAlreadyRegistered = anyOrNull()
    }

    @Test
    fun `resolveNextDestination redirects to the already registered step when the property is already registered`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(true)
        val mockAlreadyRegisteredStep = mock<RequestableStep<*, *, *>>()
        whenever(mockAlreadyRegisteredStep.currentJourneyId).thenReturn(journeyId)
        whenever(mockDependencies.alreadyRegisteredStep).thenReturn(mockAlreadyRegisteredStep)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockAlreadyRegisteredStep, assertIs<Destination.VisitableStep>(result).step)
        verifyNoInteractions(mockPaymentService, mockPaymentHandler)
        verify(mockState, never()).paymentQuote
    }

    @Test
    fun `resolveNextDestination creates an online payment and redirects to GOV UK Pay when not acting as a landlord`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val quote = stubCurrentQuote()
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)
        whenever(mockPaymentHandler.createPayment(quote)).thenReturn(PaymentCreationResult.NewPayment("https://pay.example.test/next"))

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals("https://pay.example.test/next", assertIs<Destination.ExternalUrl>(result).externalUrl)
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
        verify(mockPaymentHandler, never()).getQuote(any())
        verify(mockState, never()).paymentQuote = anyOrNull()
    }

    @Test
    fun `resolveNextDestination redirects to the cardholder details step without creating a payment when acting as a landlord`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        stubCurrentQuote()
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(SYSTEM_OPERATOR_ID)
        val mockCardholderDetailsStep = mock<CardholderDetailsStep>()
        whenever(mockCardholderDetailsStep.currentJourneyId).thenReturn(journeyId)
        whenever(mockState.cardholderDetailsStep).thenReturn(mockCardholderDetailsStep)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockCardholderDetailsStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockPaymentHandler, never()).createPayment(any())
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
        verify(mockPaymentHandler, never()).getQuote(any())
        verify(mockState, never()).paymentQuote = anyOrNull()
    }

    @Test
    fun `resolveNextDestination redirects to the no payment due destination without creating a payment when the quote is zero`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today, amountInPence = 0))
        stubSubmittedQuoteDate(today.toString())
        whenever(mockDependencies.noPaymentDueDestination).thenReturn(noPaymentDueDestination)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertSame(noPaymentDueDestination, result)
        verify(mockPaymentHandler, never()).createPayment(any())
        verify(mockPaymentHandler, never()).createMotoPayment(any(), any())
    }

    @Test
    fun `resolveNextDestination creates a payment for a zero quote if the journey doesn't skip payment when nothing is due`() {
        // Arrange
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val zeroQuote = createQuote(today, amountInPence = 0)
        whenever(mockState.paymentQuote).thenReturn(zeroQuote)
        stubSubmittedQuoteDate(today.toString())
        whenever(mockDependencies.noPaymentDueDestination).thenReturn(null)
        whenever(mockPaymentHandler.createPayment(zeroQuote))
            .thenReturn(PaymentCreationResult.NewPayment("https://pay.example.test/next"))

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals("https://pay.example.test/next", assertIs<Destination.ExternalUrl>(result).externalUrl)
        verify(mockPaymentHandler).createPayment(zeroQuote)
    }

    @Test
    fun `resolveNextDestination returns to the payment summary when another payment was started at the same time`() {
        // Arrange
        stubSummaryDestination()
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        val quote = stubCurrentQuote()
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)
        whenever(mockPaymentHandler.createPayment(quote)).thenReturn(PaymentCreationResult.ConcurrentPaymentStarted)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
    }

    @Test
    fun `resolveNextDestination refreshes a missing quote without creating a payment`() {
        // Arrange
        stubSummaryDestination()
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        stubSubmittedQuoteDate(today.toString())
        val refreshedQuote = createQuote(today)
        whenever(mockPaymentHandler.getQuote(today)).thenReturn(refreshedQuote)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).paymentQuote = refreshedQuote
        verify(mockPaymentHandler, never()).createPayment(any())
    }

    @Test
    fun `resolveNextDestination refreshes a quote from a previous UK day without creating a payment`() {
        // Arrange
        stubSummaryDestination()
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today.minusDays(1)))
        stubSubmittedQuoteDate(today.toString())
        val refreshedQuote = createQuote(today)
        whenever(mockPaymentHandler.getQuote(today)).thenReturn(refreshedQuote)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).paymentQuote = refreshedQuote
        verify(mockPaymentHandler, never()).createPayment(any())
    }

    @ParameterizedTest
    @MethodSource("provideStaleSubmittedQuoteDates")
    fun `resolveNextDestination refreshes the quote without creating a payment when the submitted quote date is not today`(
        submittedQuoteDate: String?,
    ) {
        // Arrange
        stubSummaryDestination()
        whenever(mockDependencies.isPropertyAlreadyRegistered).thenReturn(false)
        whenever(mockState.paymentQuote).thenReturn(createQuote(today))
        stubSubmittedQuoteDate(submittedQuoteDate)
        val refreshedQuote = createQuote(today)
        whenever(mockPaymentHandler.getQuote(today)).thenReturn(refreshedQuote)

        // Act
        val result = stepConfig.resolveNextDestination(mockState, defaultDestination)

        // Assert
        assertEquals(mockPaymentSummaryStep, assertIs<Destination.VisitableStep>(result).step)
        verify(mockState).paymentQuote = refreshedQuote
        verify(mockPaymentHandler, never()).createPayment(any())
    }

    private fun stubSubmittedQuoteDate(quoteDate: String?) {
        whenever(mockState.getStepData(PaymentSummaryStep.ROUTE_SEGMENT))
            .thenReturn(quoteDate?.let { mapOf("quoteDate" to it) } ?: emptyMap())
    }

    private fun stubSummaryContent(
        quote: PropertyPaymentQuote,
        firstChargeableDate: LocalDate,
    ) {
        whenever(mockDependencies.paymentSummaryAddressLines).thenReturn(listOf("1 Example Road", "EG1 2AB", "England"))
        whenever(mockPaymentHandler.getQuote(any())).thenReturn(quote)
        whenever(mockPaymentService.getAnnualFeeInPence()).thenReturn(2000)
        whenever(mockPaymentService.getFirstChargeableDate(quote.chargeablePeriodStartDate)).thenReturn(firstChargeableDate)
    }

    private fun stubSummaryDestination() {
        whenever(mockState.paymentSummaryStep).thenReturn(mockPaymentSummaryStep)
        whenever(mockPaymentSummaryStep.currentJourneyId).thenReturn(journeyId)
    }

    private fun stubCurrentQuote(): PropertyPaymentQuote {
        val quote = createQuote(today)
        whenever(mockState.paymentQuote).thenReturn(quote)
        stubSubmittedQuoteDate(today.toString())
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
        private const val PAYMENT_SUMMARY_TEMPLATE = "forms/paymentSummary"

        @JvmStatic
        fun provideStaleSubmittedQuoteDates() =
            listOf(
                Arguments.of(LocalDate.now(DateTimeHelper.UK_ZONE).minusDays(1).toString()),
                Arguments.of("not-a-date"),
                Arguments.of(null),
            )
    }
}
