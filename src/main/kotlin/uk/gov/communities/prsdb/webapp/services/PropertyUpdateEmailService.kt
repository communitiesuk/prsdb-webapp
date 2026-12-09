package uk.gov.communities.prsdb.webapp.services

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail.Companion.JOINT_LANDLORD
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail.Companion.LETTING_AGENT
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationEmail.Companion.YOU
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmationEmail

@PrsdbWebService
class PropertyUpdateEmailService(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val updateConfirmationEmailService: EmailNotificationService<PropertyUpdateConfirmationEmail>,
    private val lettingAgentRemovedEmailService: EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmationEmail>,
    private val currentUserService: CurrentUserService,
) {
    fun sendUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        val actingLandlord = userToLandlordService.getCurrentLandlordForUserOrNull()
        if (actingLandlord == null) {
            if (propertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)) {
                sendLettingAgentUpdateEmails(propertyId, updatedBullets)
                return
            }
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No acting landlord was found for the update to property ownership $propertyId",
            )
        }
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        val buildEmail = updateEmailBuilder(propertyOwnership, updatedBullets)

        sendToLandlordUpdateRecipients(updateConfirmationEmailService, propertyOwnership, actingLandlord) { recipientName, updater ->
            buildEmail(recipientName, updater, false)
        }
    }

    fun sendUpdateWithLettingAgentRemovedEmails(
        propertyId: Long,
        updatedMessage: String,
        lettingAgentEmail: String,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        val actingLandlord = userToLandlordService.getCurrentLandlordForUser()
        val prn = propertyOwnership.prn()
        val propertyRecordUrl = propertyOwnership.propertyRecordUrl()

        sendToLandlordUpdateRecipients(lettingAgentRemovedEmailService, propertyOwnership, actingLandlord) { recipientName, updater ->
            PropertyUpdateWithLettingAgentRemovedConfirmationEmail(
                recipientName = recipientName,
                singleLineAddress = propertyOwnership.address.singleLineAddress,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = prn,
                updater = updater,
                updatedBullets = listOf(updatedMessage),
                lettingAgentEmail = lettingAgentEmail,
                propertyRecordUrl = propertyRecordUrl,
            )
        }
    }

    fun sendLettingAgentUpdateEmailsIfLettingAgentUpdated(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        val actingLandlord = userToLandlordService.getCurrentLandlordForUserOrNull()
        if (actingLandlord != null) {
            return
        }
        if (!propertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No acting landlord was found for the update to property ownership $propertyId",
            )
        }
        sendLettingAgentUpdateEmails(propertyId, updatedBullets)
    }

    private fun <T : EmailTemplateModel> sendToLandlordUpdateRecipients(
        emailService: EmailNotificationService<T>,
        propertyOwnership: PropertyOwnership,
        actingLandlord: Landlord,
        buildEmail: (recipientName: String, updater: String) -> T,
    ) {
        val currentUser = currentUserService.getRegisteredUserDetails()

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        currentUser.email?.let { email ->
            emailService.sendEmail(email, buildEmail(currentUser.name, YOU))
        }

        if (actingLandlord is OrganisationalLandlord) {
            // TODO PDJB-1274: Also email the organisation's editors, and use each editor's full name instead of the organisation name
            // TODO PDJB-2415: Also email the organisation's contact email address
            emailService
                .getLandlordRecipientAddresses(actingLandlord)
                .filter { it != currentUser.email }
                .forEach { address ->
                    emailService.sendEmail(address, buildEmail(actingLandlord.name, currentUser.name))
                }
        }

        // TODO PDJB-1274: For organisational joint landlords, also email the organisation's editors
        // TODO PDJB-2415: For organisational joint landlords, also email the organisation's contact email address
        propertyOwnership.landlords.filter { it.id != actingLandlord.id }.forEach { landlord ->
            emailService.sendEmailToLandlord(landlord, buildEmail(landlord.name, JOINT_LANDLORD))
        }
    }

    private fun sendLettingAgentUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        val buildEmail = updateEmailBuilder(propertyOwnership, updatedBullets)

        // TODO PDJB-2422: Also send the letting agent a copy of the update they made
        // TODO PDJB-1274: For organisational landlords, also email the organisation's editors, addressing to each editor's full name
        // TODO PDJB-2415: For organisational landlords, also email the organisation's contact email address
        propertyOwnership.landlords.forEach { landlord ->
            updateConfirmationEmailService.sendEmailToLandlord(landlord, buildEmail(landlord.name, LETTING_AGENT, true))
        }
    }

    private fun updateEmailBuilder(
        propertyOwnership: PropertyOwnership,
        updatedBullets: List<String>,
    ): (recipientName: String, updater: String, updaterIsLettingAgent: Boolean) -> PropertyUpdateConfirmationEmail {
        val prn = propertyOwnership.prn()
        val propertyRecordUrl = propertyOwnership.propertyRecordUrl()
        return { recipientName, updater, updaterIsLettingAgent ->
            PropertyUpdateConfirmationEmail(
                recipientName = recipientName,
                singleLineAddress = propertyOwnership.address.singleLineAddress,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = prn,
                updater = updater,
                updatedBullets = updatedBullets,
                propertyRecordUrl = propertyRecordUrl,
                updaterIsLettingAgent = updaterIsLettingAgent,
            )
        }
    }

    private fun PropertyOwnership.prn() = RegistrationNumberDataModel.fromRegistrationNumber(registrationNumber).toString()

    private fun PropertyOwnership.propertyRecordUrl() = absoluteUrlProvider.buildPropertyDetailsUri(id).toString()
}
