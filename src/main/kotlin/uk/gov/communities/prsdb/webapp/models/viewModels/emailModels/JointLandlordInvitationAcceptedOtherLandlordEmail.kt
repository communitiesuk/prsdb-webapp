package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class JointLandlordInvitationAcceptedOtherLandlordEmail(
    val recipientName: String,
    val inviteeName: String,
    val propertyAddress: String,
    val propertyRecordUrl: String,
    val prn: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val inviteeNameKey = "invitee name"
    private val propertyAddressKey = "property address"
    private val propertyRecordUrlKey = "property record url"
    private val prnKey = "prn"
    private val footerKey = "footer"

    override val template = EmailTemplate.JOINT_LANDLORD_INVITATION_ACCEPTED_OTHER_LANDLORD_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            inviteeNameKey to inviteeName,
            propertyAddressKey to propertyAddress,
            propertyRecordUrlKey to propertyRecordUrl,
            prnKey to prn,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
