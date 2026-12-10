package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import uk.gov.communities.prsdb.webapp.helpers.PaymentHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PropertyRegistrationConfirmationEmail(
    val recipientName: String,
    val singleLineAddress: String,
    val multiLineAddress: String,
    val prn: String,
    val propertyUrl: String,
    val isOccupied: Boolean,
    val provideLaterDeadline: LocalDate?,
    val jointLandlordEmails: List<String>? = null,
    val isDelegatedToLettingAgent: Boolean = false,
    val licenseProvideLater: Boolean = false,
    val gasSafetyCertProvideLater: Boolean = false,
    val electricalSafetyCertProvideLater: Boolean = false,
    val epcProvideLater: Boolean = false,
    val tenancyProvideLater: Boolean = false,
    val landlordReactivated: Boolean = false,
    // TODO PDJB-1734: Make non-nullable when the PAYMENTS flag is removed
    val paymentDetails: PaymentDetails? = null,
) : EmailTemplateModel {
    data class PaymentDetails(
        val amountInPence: Int,
        val paymentDate: LocalDate,
        val renewalDate: LocalDate,
    )

    private val recipientNameKey = "recipient name"
    private val singleLineAddressKey = "single line address"
    private val addressKey = "property address"
    private val prnKey = "prn"
    private val propertyUrlKey = "property url"
    private val hasRemainingActionsKey = "hasRemainingActions"
    private val hasMissingDetailsKey = "hasMissingDetails"
    private val missingDetailsListKey = "missingDetailsList"
    private val missingDetailsDeadlineTextKey = "missingDetailsDeadlineText"
    private val hasDelegatedToLettingAgentKey = "hasDelegatedToLettingAgent"
    private val lettingAgentProvideListKey = "lettingAgentProvideList"
    private val lettingAgentDeadlineTextKey = "lettingAgentDeadlineText"
    private val hasJointLandlordsKey = "hasJointLandlords"
    private val landlordInvitesKey = "landlordInvites"
    private val landlordReactivatedKey = "landlordReactivated"
    private val paymentAmountKey = "payment amount"
    private val paymentDateKey = "payment date"
    private val renewalDateKey = "renewal date"
    private val footerKey = "footer"

    // TODO PDJB-1734: Always use PROPERTY_REGISTRATION_CONFIRMATION_WITH_PAYMENT when the PAYMENTS flag is removed
    override val template =
        if (paymentDetails != null) {
            EmailTemplate.PROPERTY_REGISTRATION_CONFIRMATION_WITH_PAYMENT
        } else {
            EmailTemplate.PROPERTY_REGISTRATION_CONFIRMATION
        }

    override fun toHashMap(): HashMap<String, String> {
        val missingDetails = buildMissingDetailsList()
        val showMissingDetails = !isDelegatedToLettingAgent && isOccupied && missingDetails.isNotEmpty()
        val showLettingAgentDetails = isDelegatedToLettingAgent && isOccupied
        val hasJointLandlords = !jointLandlordEmails.isNullOrEmpty()

        val baseMap =
            hashMapOf(
                recipientNameKey to recipientName,
                singleLineAddressKey to singleLineAddress,
                addressKey to multiLineAddress,
                prnKey to prn,
                propertyUrlKey to propertyUrl,
                hasRemainingActionsKey to (showMissingDetails || showLettingAgentDetails || hasJointLandlords).toNotifyYesNo(),
                hasMissingDetailsKey to showMissingDetails.toNotifyYesNo(),
                missingDetailsListKey to if (showMissingDetails) formatAsBulletList(missingDetails) else "",
                missingDetailsDeadlineTextKey to
                    if (showMissingDetails) "^ Add these details before ${formatDeadline()}." else "",
                hasDelegatedToLettingAgentKey to showLettingAgentDetails.toNotifyYesNo(),
                lettingAgentProvideListKey to if (showLettingAgentDetails) buildLettingProvideList() else "",
                lettingAgentDeadlineTextKey to
                    if (showLettingAgentDetails) {
                        "^ These details must be provided by ${formatDeadline()}. " +
                            "We’ll notify you by email when any of this information is added."
                    } else {
                        ""
                    },
                hasJointLandlordsKey to hasJointLandlords.toNotifyYesNo(),
                landlordInvitesKey to if (hasJointLandlords) formatAsBulletList(jointLandlordEmails) else "",
                landlordReactivatedKey to landlordReactivated.toNotifyYesNo(),
                footerKey to GET_HELP_EMAIL_FOOTER,
            )

        // TODO PDJB-1734: Always add the payment details when the PAYMENTS flag is removed
        paymentDetails?.let {
            baseMap[paymentAmountKey] = PaymentHelper.formatPence(it.amountInPence)
            baseMap[paymentDateKey] = it.paymentDate.format(DATE_FORMATTER)
            baseMap[renewalDateKey] = it.renewalDate.format(DATE_FORMATTER)
        }

        return baseMap
    }

    private fun formatDeadline(): String =
        requireNotNull(provideLaterDeadline) { "A provide later deadline is required when there are details left to provide" }
            .format(DATE_FORMATTER)

    private fun buildMissingDetailsList(): List<String> =
        listOfNotNull(
            "licensing details".takeIf { licenseProvideLater },
            "gas safety certificate".takeIf { gasSafetyCertProvideLater },
            "electrical safety certificate".takeIf { electricalSafetyCertProvideLater },
            "energy performance certificate (EPC)".takeIf { epcProvideLater },
            "tenancy details".takeIf { tenancyProvideLater },
        )

    private fun buildLettingProvideList(): String {
        val items =
            listOf(
                "licensing details",
                "gas safety certificate",
                "electrical safety certificate",
                "energy performance certificate (EPC)",
                "tenancy details",
            )
        return formatAsBulletList(items)
    }

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    }
}
