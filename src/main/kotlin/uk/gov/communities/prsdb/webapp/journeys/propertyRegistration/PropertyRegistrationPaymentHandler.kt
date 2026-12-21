package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentHandler
import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentCreationResult
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyPaymentQuote
import uk.gov.communities.prsdb.webapp.services.AddressAvailabilityService
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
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
        checkConfirmationLetterCanBeBuilt(payer)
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
    ): PaymentCreationResult {
        checkConfirmationLetterCanBeBuilt(currentUserService.getRegisteredUserDetails())
        return paymentService.createPropertyRegistrationMotoPayment(
            state.journeyId,
            state.loggedInLandlordEmailAtStartOfJourney,
            quote,
            cardholderName,
        )
    }

    override fun getStoredPaymentStatus(paymentReference: String) =
        paymentService.getStoredPropertyRegistrationPaymentStatus(state.journeyId, paymentReference)

    override fun finalisePayment(
        paymentId: String,
        govUkPayStatus: PaymentStatus,
    ): PaymentStatus {
        val registrationData =
            propertyRegistrationDataModelFactory
                .fromJourneyState(state)
                .copy(confirmationLetterDetails = getConfirmationLetterDetailsOrNull(currentUserService.getRegisteredUserDetails()))
        return paymentService.finalisePayment(paymentId, govUkPayStatus, registrationData)
    }

    // Throws before the payment is created, so the landlord can't pay for a registration whose confirmation can't be sent
    private fun checkConfirmationLetterCanBeBuilt(user: RegisteredUserDetails) {
        getConfirmationLetterDetailsOrNull(user)
    }

    // ADS users have no email address, so they're posted the details they entered on the check your answers page
    private fun getConfirmationLetterDetailsOrNull(user: RegisteredUserDetails): String? {
        if (!user.email.isNullOrBlank()) return null
        checkNotNull(user.address) { "ADS user for journey ${state.journeyId} has no postal address for their confirmation letter" }
        return cyaLetterTextHelper.getLetterText(state)
    }

    override fun isPropertyAlreadyRegistered(): Boolean {
        val uprn = state.propertyDetailsTask.addressTask.getAddress().uprn ?: return false
        return addressAvailabilityService.isAddressOwned(uprn)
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
