package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import java.net.URI

data class JointLandlordInvitationEmail(
    val senderName: String,
    val propertyAddress: String,
    val singleLineAddress: String,
    val invitationUri: URI,
) : EmailTemplateModel {
    private val senderNameKey = "senderName"
    private val propertyAddressesKey = "propertyAddresses"
    private val singleLineAddressKey = "single line address"
    private val invitationUrlKey = "invitation url"
    private val footerKey = "footer"

    override val template = EmailTemplate.JOINT_LANDLORD_INVITATION_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            senderNameKey to senderName,
            propertyAddressesKey to propertyAddress,
            singleLineAddressKey to singleLineAddress,
            invitationUrlKey to invitationUri.toString(),
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
