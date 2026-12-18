package uk.gov.communities.prsdb.webapp.services

import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.constants.enums.NotificationChannel
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

@Service
class EmailOrLetterNotificationService(
    private val emailNotificationService: EmailNotificationService<EmailTemplateModel>,
    private val letterNotificationService: LetterNotificationService<LetterTemplateModel>,
) {
    // Recipients without an email address, such as users with assisted digital support, are posted a letter instead.
    // Only the email or letter that's sent is built.
    fun sendEmailOrLetter(
        recipientName: String,
        emailAddress: String?,
        postalAddress: AddressDataModel?,
        buildEmail: () -> EmailTemplateModel,
        buildLetter: () -> LetterTemplateModel,
    ): NotificationChannel {
        if (emailAddress.isNullOrBlank()) {
            if (postalAddress == null) {
                throw PrsdbWebException("Recipient has no email address or postal address")
            }

            letterNotificationService.sendLetter(LetterAddressDataModel.fromNameAndAddress(recipientName, postalAddress), buildLetter())
            return NotificationChannel.LETTER
        }

        emailNotificationService.sendEmail(emailAddress, buildEmail())
        return NotificationChannel.EMAIL
    }
}
