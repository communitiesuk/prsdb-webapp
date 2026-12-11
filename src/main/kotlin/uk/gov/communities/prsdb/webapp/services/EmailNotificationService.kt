package uk.gov.communities.prsdb.webapp.services

import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.constants.ASYNCHRONOUS_EMAIL_SENDING
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.exceptions.NoLandlordEmailRecipientsException
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel

@Service
class EmailNotificationService<in EmailModel : EmailTemplateModel>(
    private val emailDeliveryService: EmailDeliveryService,
    private val emailQueueService: EmailQueueService,
    private val featureFlagManager: FeatureFlagManager,
) {
    fun sendEmail(
        recipientAddress: String,
        email: EmailModel,
    ) {
        if (featureFlagManager.checkFeature(ASYNCHRONOUS_EMAIL_SENDING)) {
            emailQueueService.enqueue(recipientAddress, email)
        } else if (recipientAddress == ADS_USER_SENTINEL_EMAIL_ADDRESS) {
            // TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
            println("${email.template.name} email was addressed to an ADS user, who has no email address, so it has been dropped.")
        } else {
            emailDeliveryService.deliverEmail(recipientAddress, email)
        }
    }

    fun sendEmailToLandlord(
        landlord: Landlord,
        email: EmailModel,
    ) {
        getLandlordRecipientAddresses(landlord).forEach { recipientAddress ->
            sendEmail(recipientAddress, email)
        }
    }

    fun sendEmailSynchronously(
        recipientAddress: String,
        email: EmailModel,
    ) {
        emailDeliveryService.deliverEmail(recipientAddress, email)
    }

    fun getLandlordRecipientAddresses(landlord: Landlord): List<String> {
        val recipientAddresses =
            when (landlord) {
                // TODO PDJB-1952: Decide whether ADS users receive the notifications that call this method by letter or not at all.
                is IndividualLandlord -> listOf(landlord.email.orAdsUserSentinel())

                is OrganisationalLandlord -> landlord.adminEmailAddresses.ifEmpty { throw NoLandlordEmailRecipientsException(landlord.id) }

                else -> throw IllegalArgumentException("Unsupported landlord type: ${landlord::class.simpleName}")
            }

        return recipientAddresses
    }
}
