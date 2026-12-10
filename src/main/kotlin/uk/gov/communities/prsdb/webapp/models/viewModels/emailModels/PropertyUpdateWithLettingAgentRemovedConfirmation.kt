package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class PropertyUpdateWithLettingAgentRemovedConfirmation(
    val recipientName: String,
    val singleLineAddress: String,
    val propertyAddress: String,
    val prn: String,
    val updater: PropertyUpdater,
    val updatedBullets: List<String>,
    val lettingAgentEmail: String,
    val propertyRecordUrl: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val singleLineAddressKey = "single line address"
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val updaterKey = "updater"
    private val updatedBulletsKey = "updated bullets"
    private val lettingAgentEmailKey = "letting agent email"
    private val propertyRecordUrlKey = "property record url"
    private val footerKey = "footer"

    override val template = EmailTemplate.PROPERTY_UPDATE_WITH_LETTING_AGENT_REMOVED_CONFIRMATION

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            singleLineAddressKey to singleLineAddress,
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            updaterKey to updater.text,
            updatedBulletsKey to formatAsBulletList(updatedBullets),
            lettingAgentEmailKey to lettingAgentEmail,
            propertyRecordUrlKey to propertyRecordUrl,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
