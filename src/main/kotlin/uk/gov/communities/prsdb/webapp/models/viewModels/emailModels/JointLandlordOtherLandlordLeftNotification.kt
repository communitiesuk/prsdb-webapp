package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

data class JointLandlordOtherLandlordLeftNotification(
    val leavingLandlord: String,
    val notifiedLandlord: String,
    val address: String,
    val prn: String,
    val propertyRecordUrl: String,
) : EmailTemplateModel {
    private val leavingLandlordKey = "leaving landlord"
    private val notifiedLandlordKey = "notified landlord"
    private val addressKey = "property address"
    private val propertyRecordUrlKey = "property record url"
    private val prnKey = "prn"
    private val footerKey = "footer"

    override val template = EmailTemplate.JOINT_LANDLORD_OTHER_LANDLORD_LEFT_NOTIFICATION

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            leavingLandlordKey to leavingLandlord,
            notifiedLandlordKey to notifiedLandlord,
            addressKey to address,
            propertyRecordUrlKey to propertyRecordUrl,
            prnKey to prn,
            footerKey to GET_HELP_EMAIL_FOOTER,
        )
}
