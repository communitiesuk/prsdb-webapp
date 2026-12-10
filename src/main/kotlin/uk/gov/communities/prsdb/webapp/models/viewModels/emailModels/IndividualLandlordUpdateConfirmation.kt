package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import java.net.URI

data class IndividualLandlordUpdateConfirmation(
    val landlordName: String,
    val registrationNumber: String,
    val dashboardUrl: URI,
    val updatedDetail: String,
) : EmailTemplateModel {
    private val landlordNameKey = "landlord name"
    private val registrationNumberKey = "registration number"
    private val dashboardUrlKey = "dashboard url"
    private val updatedDetailKey = "updated detail"
    private val footerKey = "footer"

    override val template = EmailTemplate.INDIVIDUAL_LANDLORD_UPDATE_CONFIRMATION

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            landlordNameKey to landlordName,
            registrationNumberKey to registrationNumber,
            dashboardUrlKey to dashboardUrl.toASCIIString(),
            updatedDetailKey to formatAsBulletList(listOf(updatedDetail)),
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
