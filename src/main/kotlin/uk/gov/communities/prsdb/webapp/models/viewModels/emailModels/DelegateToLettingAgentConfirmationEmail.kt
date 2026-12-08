package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class DelegateToLettingAgentConfirmationEmail(
    val recipientName: String,
    val propertyAddress: String,
    val prn: String,
    val lettingAgentEmail: String,
    val propertyRecordUrl: String,
    val footer: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val lettingAgentEmailKey = "letting agent email"
    private val propertyRecordUrlKey = "property record url"
    private val footerKey = "footer"

    override val template = EmailTemplate.DELEGATE_TO_LETTING_AGENT_CONFIRMATION_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            lettingAgentEmailKey to lettingAgentEmail,
            propertyRecordUrlKey to propertyRecordUrl,
            footerKey to footer,
        )
}
