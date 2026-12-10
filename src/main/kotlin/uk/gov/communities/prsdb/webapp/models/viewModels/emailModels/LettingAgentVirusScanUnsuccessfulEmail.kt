package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class LettingAgentVirusScanUnsuccessfulEmail(
    val certificateType: String,
    val propertyAddress: String,
) : EmailTemplateModel {
    private val certificateTypeKey = "certificate type"
    private val propertyAddressKey = "property address"
    private val footerKey = "footer"

    override val template = EmailTemplate.LETTING_AGENT_VIRUS_SCAN_UNSUCCESSFUL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            certificateTypeKey to certificateType,
            propertyAddressKey to propertyAddress,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
