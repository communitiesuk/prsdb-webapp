package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class SwitchToIndividualConfirmationEmail(
    val landlordName: String,
    val propertyAddress: String,
    val prn: String,
) : EmailTemplateModel {
    private val landlordNameKey = "landlord name"
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val footerKey = "footer"

    override val template = EmailTemplate.SWITCH_TO_INDIVIDUAL_CONFIRMATION

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            landlordNameKey to landlordName,
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
