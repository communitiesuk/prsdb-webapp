package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class JointLandlordInvitationCancellationInviteeEmail(
    val propertyAddress: String,
    val prn: String,
) : EmailTemplateModel {
    private val propertyAddressKey = "property address"
    private val prnKey = "prn"
    private val footerKey = "footer"

    override val template = EmailTemplate.JOINT_LANDLORD_INVITATION_CANCELLATION_INVITEE_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            propertyAddressKey to propertyAddress,
            prnKey to prn,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
