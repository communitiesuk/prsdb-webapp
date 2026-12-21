package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

data class AssistedLandlordRegistrationConfirmationLetter(
    val landlordName: String,
    val lrn: String,
    val registrationDetails: String,
) : LetterTemplateModel {
    override val template = LetterTemplate.ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_LETTER

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            "landlord name" to landlordName,
            "LRN" to lrn,
            "registration details" to registrationDetails,
            "contact details" to LETTER_CONTACT_DETAILS,
            "footer" to LETTER_FOOTER,
        )
}
