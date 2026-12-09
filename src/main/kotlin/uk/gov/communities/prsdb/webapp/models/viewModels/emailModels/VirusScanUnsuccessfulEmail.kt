package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class VirusScanUnsuccessfulEmail(
    val recipientName: String,
    val certificateType: String,
    val propertyAddress: String,
    val prn: String?,
    val linkUrl: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val certificateTypeKey = "certificate type"
    private val propertyAddressKey = "property address"
    private val isRegisteredKey = "is registered"
    private val prnKey = "prn"
    private val linkTextKey = "link text"
    private val linkUrlKey = "link url"
    private val footerKey = "footer"

    override val template = EmailTemplate.VIRUS_SCAN_UNSUCCESSFUL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            certificateTypeKey to certificateType,
            propertyAddressKey to propertyAddress,
            isRegisteredKey to (prn != null).toNotifyYesNo(),
            prnKey to (prn ?: ""),
            linkTextKey to if (prn != null) GO_TO_PROPERTY else GO_TO_DASHBOARD,
            linkUrlKey to linkUrl,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )

    companion object {
        private const val GO_TO_PROPERTY = "Go to property"
        private const val GO_TO_DASHBOARD = "Go to dashboard"
    }
}
