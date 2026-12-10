package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import java.net.URI

data class OrganisationalLandlordInvitationEmail(
    val inviterName: String,
    val organisationName: String,
    val invitationUri: URI,
) : EmailTemplateModel {
    private val inviterNameKey = "admin name"
    private val organisationNameKey = "organisation name"
    private val invitationUrlKey = "invitation url"
    private val footerKey = "footer"

    override val template = EmailTemplate.ORGANISATIONAL_LANDLORD_INVITATION_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            inviterNameKey to inviterName,
            organisationNameKey to organisationName,
            invitationUrlKey to invitationUri.toString(),
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
