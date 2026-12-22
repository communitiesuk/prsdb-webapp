package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater

data class CancelDelegationLandlordConfirmationLetter(
    val recipientName: String,
    val updater: PropertyUpdater,
    val propertyAddress: String,
    val prn: String,
    val lettingAgentEmail: String,
) : LetterTemplateModel {
    override val template = LetterTemplate.CANCEL_DELEGATION_LANDLORD_CONFIRMATION_LETTER

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            "recipient name" to recipientName,
            "updater" to updater.text,
            "property address" to propertyAddress,
            "prn" to prn,
            "letting agent email" to lettingAgentEmail,
            "contact details" to LETTER_CONTACT_DETAILS,
            "footer" to LETTER_FOOTER,
        )
}
