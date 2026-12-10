package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import uk.gov.communities.prsdb.webapp.constants.LETTING_AGENT_PRIVACY_NOTICE_URL

data class DelegateToLettingAgentInvitationWithDeadlineEmail(
    val propertyAddress: String,
    val registrationNumber: String,
    val invitationLink: String,
    val deadlineDate: String,
    val singleLineAddress: String,
) : EmailTemplateModel {
    private val propertyAddressKey = "property address"
    private val registrationNumberKey = "registration number"
    private val invitationLinkKey = "invitation link"
    private val deadlineDateKey = "deadline date"
    private val singleLineAddressKey = "single line address"
    private val footerKey = "footer"
    private val privacyNoticeUrlKey = "letting agent privacy notice url"

    override val template = EmailTemplate.DELEGATE_TO_LETTING_AGENT_INVITATION_WITH_DEADLINE_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            propertyAddressKey to propertyAddress,
            registrationNumberKey to registrationNumber,
            invitationLinkKey to invitationLink,
            deadlineDateKey to deadlineDate,
            singleLineAddressKey to singleLineAddress,
            footerKey to GET_HELP_EMAIL_FOOTER,
            privacyNoticeUrlKey to LETTING_AGENT_PRIVACY_NOTICE_URL,
        )
}
