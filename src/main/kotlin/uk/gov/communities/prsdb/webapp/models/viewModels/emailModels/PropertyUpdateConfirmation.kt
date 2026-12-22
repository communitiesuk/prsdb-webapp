package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class PropertyUpdateConfirmation(
    val recipientName: String?,
    val singleLineAddress: String,
    val propertyAddress: String,
    val prn: String,
    val displayedUpdater: String,
    val showResponsibleInset: Boolean,
    val updatedBullets: List<String>,
    val propertyRecordUrl: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val singleLineAddressKey = "single line address"
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val displayedUpdaterKey = "displayed updater"
    private val showResponsibleInsetKey = "show responsible inset"
    private val updatedBulletsKey = "updated bullets"
    private val propertyRecordUrlKey = "property record url"
    private val footerKey = "footer"

    override val template =
        if (recipientName != null) {
            EmailTemplate.PROPERTY_UPDATE_CONFIRMATION
        } else {
            EmailTemplate.PROPERTY_UPDATE_CONFIRMATION_NO_RECIPIENT_NAME
        }

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            singleLineAddressKey to singleLineAddress,
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            displayedUpdaterKey to displayedUpdater,
            showResponsibleInsetKey to showResponsibleInset.toNotifyYesNo(),
            updatedBulletsKey to formatAsBulletList(updatedBullets),
            propertyRecordUrlKey to propertyRecordUrl,
            footerKey to GET_HELP_EMAIL_FOOTER,
        ).apply { recipientName?.let { put(recipientNameKey, it) } }
}
