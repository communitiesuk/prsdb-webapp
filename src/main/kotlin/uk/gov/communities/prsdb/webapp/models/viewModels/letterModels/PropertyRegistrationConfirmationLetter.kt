package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import uk.gov.communities.prsdb.webapp.helpers.PaymentHelper
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyRegistrationConfirmationEmail
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PropertyRegistrationConfirmationLetter(
    val recipientName: String,
    val propertyAddress: String,
    val prn: String,
    val registrationDetails: String,
    val paymentDetails: PropertyRegistrationConfirmationEmail.PaymentDetails,
) : LetterTemplateModel {
    override val template = LetterTemplate.PROPERTY_REGISTRATION_CONFIRMATION_LETTER

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            "recipient name" to recipientName,
            "property address" to propertyAddress,
            "prn" to prn,
            "registration details" to registrationDetails,
            "payment amount" to PaymentHelper.formatPence(paymentDetails.amountInPence),
            "payment date" to paymentDetails.paymentDate.format(DATE_FORMATTER),
            "renewal date" to paymentDetails.renewalDate.format(DATE_FORMATTER),
        )

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    }
}
