package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

// TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
data class PropertyUpdateConfirmationBefore2465(
    val recipientName: String,
    val singleLineAddress: String,
    val propertyAddress: String,
    val prn: String,
    val updater: PropertyUpdater,
    val updatedBullets: List<String>,
    val propertyRecordUrl: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val singleLineAddressKey = "single line address"
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val updaterKey = "updater"
    private val updaterIsLettingAgentKey = "updater is letting agent"
    private val updatedBulletsKey = "updated bullets"
    private val propertyRecordUrlKey = "property record url"
    private val footerKey = "footer"

    override val template = EmailTemplate.PROPERTY_UPDATE_CONFIRMATION_BEFORE_2465

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            singleLineAddressKey to singleLineAddress,
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            updaterKey to updater.text,
            // TODO PDJB-2422: Make sure not to show this inset text if we send this email to letting agents
            updaterIsLettingAgentKey to (updater == PropertyUpdater.LETTING_AGENT).toNotifyYesNo(),
            updatedBulletsKey to formatAsBulletList(updatedBullets),
            propertyRecordUrlKey to propertyRecordUrl,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
