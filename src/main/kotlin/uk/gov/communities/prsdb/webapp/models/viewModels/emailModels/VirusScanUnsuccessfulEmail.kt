package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class VirusScanUnsuccessfulEmail(
    val recipientName: String,
    val certificateType: String,
    val propertyAddress: String,
    val dashboardUrl: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val certificateTypeKey = "certificate type"
    private val propertyAddressKey = "property address"
    private val dashboardUrlKey = "urlDashboard"
    private val footerKey = "footer"

    override val template = EmailTemplate.VIRUS_SCAN_UNSUCCESSFUL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            certificateTypeKey to certificateType,
            propertyAddressKey to propertyAddress,
            dashboardUrlKey to dashboardUrl,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
