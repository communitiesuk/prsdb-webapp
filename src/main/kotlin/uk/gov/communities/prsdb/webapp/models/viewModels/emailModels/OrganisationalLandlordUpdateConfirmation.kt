package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import java.net.URI

data class OrganisationalLandlordUpdateConfirmation(
    val recipientName: String,
    val organisationName: String,
    val registrationNumber: String,
    val dashboardUrl: URI,
    val updatedDetail: String,
) : EmailTemplateModel {
    private val recipientNameKey = "recipient name"
    private val organisationNameKey = "organisation name"
    private val registrationNumberKey = "registration number"
    private val dashboardUrlKey = "dashboard url"
    private val updatedDetailKey = "updated detail"
    private val footerKey = "footer"

    override val template = EmailTemplate.ORGANISATIONAL_LANDLORD_UPDATE_CONFIRMATION

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            recipientNameKey to recipientName,
            organisationNameKey to organisationName,
            registrationNumberKey to registrationNumber,
            dashboardUrlKey to dashboardUrl.toASCIIString(),
            updatedDetailKey to formatAsBulletList(listOf(updatedDetail)),
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
