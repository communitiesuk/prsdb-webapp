package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class PropertyUpdateNotificationEmail(
    val recipientName: String,
    val singleLineAddress: String,
    val propertyAddress: String,
    val prn: String,
    val updater: String,
    val updatedBullets: List<String>,
    val propertyRecordUrl: String,
    val updaterIsLettingAgent: Boolean = false,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val singleLineAddressKey = "single line address"
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val updaterKey = "updater"
    private val updatedBulletsKey = "updated bullets"
    private val propertyRecordUrlKey = "property record url"
    private val updaterIsLettingAgentKey = "updater is letting agent"
    private val footerKey = "footer"

    override val template = EmailTemplate.PROPERTY_UPDATE_NOTIFICATION_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            singleLineAddressKey to singleLineAddress,
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            updaterKey to updater,
            updatedBulletsKey to formatAsBulletList(updatedBullets),
            propertyRecordUrlKey to propertyRecordUrl,
            updaterIsLettingAgentKey to updaterIsLettingAgent.toNotifyYesNo(),
            footerKey to GET_HELP_EMAIL_FOOTER,
        )

    companion object {
        const val YOU = "You"
        const val JOINT_LANDLORD = "A joint landlord"
        const val LETTING_AGENT = "Your letting agent"
    }
}
