package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.tasks.PropertyDetailsTask
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.tasks.PropertyRegistrationAddressTask
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentStatusCheckDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.services.AddressAvailabilityService
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
import uk.gov.communities.prsdb.webapp.services.PaymentService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPropertyRegistrationData
import java.time.LocalDate

@ExtendWith(MockitoExtension::class)
class PropertyRegistrationPaymentHandlerTests {
    @Mock
    private lateinit var mockState: PropertyRegistrationJourneyState

    @Mock
    private lateinit var mockPaymentService: PaymentService

    @Mock
    private lateinit var mockPropertyRegistrationDataModelFactory: PropertyRegistrationDataModelFactory

    @Mock
    private lateinit var mockAddressAvailabilityService: AddressAvailabilityService

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    @Mock
    private lateinit var mockPropertyDetailsTask: PropertyDetailsTask

    @Mock
    private lateinit var mockAddressTask: PropertyRegistrationAddressTask

    @Mock
    private lateinit var mockCyaLetterTextHelper: PropertyRegistrationCyaLetterTextHelper

    private lateinit var handler: PropertyRegistrationPaymentHandler

    private val journeyId = "journey-123"
    private val paymentId = "payment-123"
    private val paymentReference = "payment-reference-123"
    private val uprn = 123L
    private val quote =
        PropertyPaymentQuote(amountInPence = 1234, quoteDate = LocalDate.of(2026, 1, 1), renewalDate = LocalDate.of(2027, 1, 1))
    private val userAddress = AddressDataModel("1 Example Road, Example Town, EG1 2AB", townName = "Example Town", postcode = "EG1 2AB")

    @BeforeEach
    fun setUp() {
        handler =
            PropertyRegistrationPaymentHandler(
                mockState,
                mockPaymentService,
                mockPropertyRegistrationDataModelFactory,
                mockAddressAvailabilityService,
                mockCurrentUserService,
                mockCyaLetterTextHelper,
            )
    }

    @Test
    fun `createPayment creates a registration payment using the landlord's email from the journey start and their cardholder details`() {
        // Arrange
        val creationResult = PaymentCreationResult.NewPayment("https://pay.example")
        whenever(mockState.journeyId).thenReturn(journeyId)
        whenever(mockState.loggedInLandlordEmailAtStartOfJourney).thenReturn("landlord@example.com")
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(RegisteredUserDetails("Arthur Dent", "current@example.com", userAddress))
        whenever(
            mockPaymentService.createPropertyRegistrationPayment(journeyId, "landlord@example.com", quote, "Arthur Dent", userAddress),
        ).thenReturn(creationResult)

        // Act
        val result = handler.createPayment(quote)

        // Assert
        assertEquals(creationResult, result)
    }

    @Test
    fun `createMotoPayment creates a registration MOTO payment with the landlord's email from the journey start and the cardholder name`() {
        // Arrange
        val cardholderName = CardholderName("Arthur", "Dent")
        val creationResult = PaymentCreationResult.NewPayment("https://paynow.example")
        whenever(mockState.journeyId).thenReturn(journeyId)
        whenever(mockState.loggedInLandlordEmailAtStartOfJourney).thenReturn("landlord@example.com")
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", "current@example.com"))
        whenever(mockPaymentService.createPropertyRegistrationMotoPayment(journeyId, "landlord@example.com", quote, cardholderName))
            .thenReturn(creationResult)

        // Act
        val result = handler.createMotoPayment(quote, cardholderName)

        // Assert
        assertEquals(creationResult, result)
    }

    @Test
    fun `createPayment does not create a payment if an ADS user's confirmation letter can't be built`() {
        // Arrange
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", null, userAddress))
        whenever(mockCyaLetterTextHelper.getLetterText(mockState)).thenThrow(IllegalStateException("Missing content"))

        // Act & Assert
        assertThrows<IllegalStateException> { handler.createPayment(quote) }
        verifyNoInteractions(mockPaymentService)
    }

    @Test
    fun `createPayment does not create a payment if an ADS user has no postal address for their confirmation letter`() {
        // Arrange
        whenever(mockState.journeyId).thenReturn(journeyId)
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", null, null))

        // Act & Assert
        assertThrows<IllegalStateException> { handler.createPayment(quote) }
        verifyNoInteractions(mockPaymentService, mockCyaLetterTextHelper)
    }

    @Test
    fun `createMotoPayment does not create a payment if an ADS user's confirmation letter can't be built`() {
        // Arrange
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", null, userAddress))
        whenever(mockCyaLetterTextHelper.getLetterText(mockState)).thenThrow(IllegalStateException("Missing content"))

        // Act & Assert
        assertThrows<IllegalStateException> { handler.createMotoPayment(quote, CardholderName("Arthur", "Dent")) }
        verifyNoInteractions(mockPaymentService)
    }

    @Test
    fun `getStoredPaymentStatus gets the stored status of the journey's payment`() {
        // Arrange
        val storedStatus = PaymentStatusCheckDataModel(paymentId = paymentId, status = PaymentStatus.CREATED)
        whenever(mockState.journeyId).thenReturn(journeyId)
        whenever(mockPaymentService.getStoredPropertyRegistrationPaymentStatus(journeyId, paymentReference)).thenReturn(storedStatus)

        // Act
        val result = handler.getStoredPaymentStatus(paymentReference)

        // Assert
        assertEquals(storedStatus, result)
    }

    @Test
    fun `finalisePayment finalises the payment with registration data built from the journey state`() {
        // Arrange
        val registrationData = MockPropertyRegistrationData.createPropertyRegistrationDataModel()
        whenever(mockPropertyRegistrationDataModelFactory.fromJourneyState(mockState)).thenReturn(registrationData)
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", "current@example.com"))
        whenever(mockPaymentService.finalisePayment(paymentId, PaymentStatus.CAPTURABLE, registrationData))
            .thenReturn(PaymentStatus.SUCCEEDED)

        // Act
        val result = handler.finalisePayment(paymentId, PaymentStatus.CAPTURABLE)

        // Assert
        assertEquals(PaymentStatus.SUCCEEDED, result)
        verifyNoInteractions(mockCyaLetterTextHelper)
    }

    @ParameterizedTest
    @NullAndEmptySource
    fun `finalisePayment adds the confirmation letter details to the registration data for a user without an email address`(
        email: String?,
    ) {
        // Arrange
        val registrationData = MockPropertyRegistrationData.createPropertyRegistrationDataModel()
        whenever(mockPropertyRegistrationDataModelFactory.fromJourneyState(mockState)).thenReturn(registrationData)
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", email, userAddress))
        whenever(mockCyaLetterTextHelper.getLetterText(mockState)).thenReturn("# Property details")
        whenever(
            mockPaymentService.finalisePayment(
                paymentId,
                PaymentStatus.CAPTURABLE,
                registrationData.copy(confirmationLetterDetails = "# Property details"),
            ),
        ).thenReturn(PaymentStatus.SUCCEEDED)

        // Act
        val result = handler.finalisePayment(paymentId, PaymentStatus.CAPTURABLE)

        // Assert
        assertEquals(PaymentStatus.SUCCEEDED, result)
    }

    @Test
    fun `finalisePayment does not finalise the payment if an ADS user's confirmation letter can't be built`() {
        // Arrange
        whenever(mockPropertyRegistrationDataModelFactory.fromJourneyState(mockState))
            .thenReturn(MockPropertyRegistrationData.createPropertyRegistrationDataModel())
        whenever(mockCurrentUserService.getRegisteredUserDetails()).thenReturn(RegisteredUserDetails("Arthur Dent", null, userAddress))
        whenever(mockCyaLetterTextHelper.getLetterText(mockState)).thenThrow(IllegalStateException("Missing content"))

        // Act & Assert
        assertThrows<IllegalStateException> { handler.finalisePayment(paymentId, PaymentStatus.CAPTURABLE) }
        verifyNoInteractions(mockPaymentService)
    }

    @Test
    fun `isPropertyAlreadyRegistered returns false without checking availability when the address has no UPRN`() {
        // Arrange
        stubAddress(AddressDataModel("1 Example Road", uprn = null))

        // Act
        val result = handler.isPropertyAlreadyRegistered()

        // Assert
        assertFalse(result)
        verifyNoInteractions(mockAddressAvailabilityService)
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `isPropertyAlreadyRegistered returns whether the address is owned when the address has a UPRN`(isAddressOwned: Boolean) {
        // Arrange
        stubAddress(AddressDataModel("1 Example Road", uprn = uprn))
        whenever(mockAddressAvailabilityService.isAddressOwned(uprn)).thenReturn(isAddressOwned)

        // Act
        val result = handler.isPropertyAlreadyRegistered()

        // Assert
        assertEquals(isAddressOwned, result)
    }

    private fun stubAddress(address: AddressDataModel) {
        whenever(mockState.propertyDetailsTask).thenReturn(mockPropertyDetailsTask)
        whenever(mockPropertyDetailsTask.addressTask).thenReturn(mockAddressTask)
        whenever(mockAddressTask.getAddress()).thenReturn(address)
    }
}
