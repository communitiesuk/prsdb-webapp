package uk.gov.communities.prsdb.webapp.local.services

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.exceptions.NotificationSendFailureReason
import uk.gov.communities.prsdb.webapp.exceptions.PersistentEmailSendException
import uk.gov.communities.prsdb.webapp.exceptions.PersistentLetterSendException
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.exceptions.TransientLetterSendException
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.EmailDeliveryService
import uk.gov.communities.prsdb.webapp.services.LetterDeliveryService

@Service
// The one-login-simulator profile is only active on NFT during performance runs, so no real emails or letters are sent
@Profile("(local & !use-notify) | one-login-simulator")
@Primary
class NotificationDeliveryStubService :
    EmailDeliveryService,
    LetterDeliveryService {
    @Value("\${local.emails.transientExceptionAddress:}")
    var transientExceptionRecipient: String? = null

    @Value("\${local.emails.persistentExceptionAddress:}")
    var persistentExceptionRecipient: String? = null

    @Value("\${local.letters.transientExceptionPostcode:}")
    var transientExceptionPostcode: String? = null

    @Value("\${local.letters.persistentExceptionPostcode:}")
    var persistentExceptionPostcode: String? = null

    override fun deliverEmail(
        recipientAddress: String,
        email: EmailTemplateModel,
    ) {
        if (recipientAddress == persistentExceptionRecipient) {
            throw PersistentEmailSendException(
                NotificationSendFailureReason.TECHNICAL,
                "Emails sent to $persistentExceptionRecipient always persistently fail",
            )
        }
        if (recipientAddress == transientExceptionRecipient) {
            throw TransientEmailSentException(
                NotificationSendFailureReason.MINUTE_LIMIT,
                "Emails sent to $transientExceptionRecipient always transiently fail",
            )
        }

        val consoleString =
            """
            ***************
            STUB EMAIL SENT
            ***************
            
            Email sent to:   $recipientAddress
            Template used:   ${email.template.name}
            Personalisation: ${email.toHashMap()}
            """.trimIndent()

        println(consoleString)
    }

    override fun deliverLetter(
        recipientAddress: LetterAddressDataModel,
        letter: LetterTemplateModel,
    ) {
        if (recipientAddress.hasPostcode(persistentExceptionPostcode)) {
            throw PersistentLetterSendException("Letters sent to $persistentExceptionPostcode always persistently fail")
        }
        if (recipientAddress.hasPostcode(transientExceptionPostcode)) {
            throw TransientLetterSendException("Letters sent to $transientExceptionPostcode always transiently fail")
        }

        val consoleString =
            """
            ****************
            STUB LETTER SENT
            ****************
            
            Letter sent to:  ${recipientAddress.addressLines.joinToString(", ")}
            Template used:   ${letter.template.name}
            Personalisation: ${letter.toHashMap()}
            """.trimIndent()

        println(consoleString)
    }

    private fun LetterAddressDataModel.hasPostcode(postcode: String?): Boolean =
        !postcode.isNullOrBlank() && addressLines.any { it.trim().endsWith(postcode) }
}
