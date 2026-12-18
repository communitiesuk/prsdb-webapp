package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration

import org.slf4j.LoggerFactory
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentHandler
import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.services.AddressAvailabilityService
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.PaymentService
import java.time.LocalDate

class PropertyRegistrationPaymentHandler(
    private val state: PropertyRegistrationJourneyState,
    private val paymentService: PaymentService,
    private val propertyRegistrationDataModelFactory: PropertyRegistrationDataModelFactory,
    private val addressAvailabilityService: AddressAvailabilityService,
    private val currentUserService: CurrentUserService,
    private val cyaLetterTextHelper: PropertyRegistrationCyaLetterTextHelper,
) : PaymentHandler {
    override fun getQuote(quoteDate: LocalDate) = paymentService.getPropertyRegistrationPaymentQuote(quoteDate)

    override fun createPayment(quote: PropertyPaymentQuote): PaymentCreationResult {
        val payer = currentUserService.getRegisteredUserDetails()
        return paymentService.createPropertyRegistrationPayment(
            state.journeyId,
            state.loggedInLandlordEmailAtStartOfJourney,
            quote,
            payer.name,
            payer.address,
        )
    }

    override fun createMotoPayment(
        quote: PropertyPaymentQuote,
        cardholderName: CardholderName,
    ) = paymentService.createPropertyRegistrationMotoPayment(
        state.journeyId,
        state.loggedInLandlordEmailAtStartOfJourney,
        quote,
        cardholderName,
    )

    override fun getStoredPaymentStatus(paymentReference: String) =
        paymentService.getStoredPropertyRegistrationPaymentStatus(state.journeyId, paymentReference)

    override fun finalisePayment(
        paymentId: String,
        govUkPayStatus: PaymentStatus,
    ): PaymentStatus {
        val registrationData =
            propertyRegistrationDataModelFactory
                .fromJourneyState(state)
                .copy(confirmationLetterDetails = getConfirmationLetterDetailsOrNull())
        return paymentService.finalisePayment(paymentId, govUkPayStatus, registrationData)
    }

    // ADS users have no email address, so they're posted the details they entered on the check your answers page
    private fun getConfirmationLetterDetailsOrNull(): String? {
        if (currentUserService.getRegisteredUserDetails().email != null) return null
        return try {
            cyaLetterTextHelper.getLetterText(state)
        } catch (exception: Exception) {
            // The landlord has already paid, so a failure here mustn't stop the property being registered
            logger.error("Failed to render the property registration confirmation letter details for journey ${state.journeyId}", exception)
            null
        }
    }

    override fun isPropertyAlreadyRegistered(): Boolean {
        val uprn = state.propertyDetailsTask.addressTask.getAddress().uprn ?: return false
        return addressAvailabilityService.isAddressOwned(uprn)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(PropertyRegistrationPaymentHandler::class.java)
    }
}

@PrsdbWebComponent
class PropertyRegistrationPaymentHandlerFactory(
    private val paymentService: PaymentService,
    private val propertyRegistrationDataModelFactory: PropertyRegistrationDataModelFactory,
    private val addressAvailabilityService: AddressAvailabilityService,
    private val currentUserService: CurrentUserService,
    private val cyaLetterTextHelper: PropertyRegistrationCyaLetterTextHelper,
) {
    fun create(state: PropertyRegistrationJourneyState): PaymentHandler =
        PropertyRegistrationPaymentHandler(
            state,
            paymentService,
            propertyRegistrationDataModelFactory,
            addressAvailabilityService,
            currentUserService,
            cyaLetterTextHelper,
        )
}
