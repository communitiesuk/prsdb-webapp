package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.enums.NotificationChannel
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

@PrsdbWebService
class EmailOrLetterNotificationService(
    private val emailNotificationService: EmailNotificationService<EmailTemplateModel>,
    private val letterNotificationService: LetterNotificationService<LetterTemplateModel>,
) {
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

    fun sendEmailOrLetterToLandlord(
        landlord: Landlord,
        buildEmail: () -> EmailTemplateModel,
        buildLetter: () -> LetterTemplateModel,
    ): NotificationChannel {
        // Organisational landlords always have an email address, so they're never posted letters
        if (landlord is IndividualLandlord && landlord.email.isNullOrBlank()) {
            // TODO PDJB-2533: Improve how letters are sent to different kinds of recipient
            val postalAddress = AddressDataModel.fromAddress(landlord.address)
            letterNotificationService.sendLetter(LetterAddressDataModel.fromNameAndAddress(landlord.name, postalAddress), buildLetter())
            return NotificationChannel.LETTER
        }

        emailNotificationService.sendEmailToLandlord(landlord, buildEmail())
        return NotificationChannel.EMAIL
    }
}
