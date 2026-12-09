package uk.gov.communities.prsdb.webapp.services

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordPropertyUpdateWithLettingAgentRemovedNotification
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail.Companion.JOINT_LANDLORD
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail.Companion.LETTING_AGENT
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateNotificationEmail.Companion.YOU
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmation

@PrsdbWebService
class PropertyUpdateEmailService(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val updateNotificationEmailService: EmailNotificationService<PropertyUpdateNotificationEmail>,
    private val lettingAgentRemovedEmailService: EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>,
    private val jointLandlordLettingAgentRemovedEmailService: EmailNotificationService<
        JointLandlordPropertyUpdateWithLettingAgentRemovedNotification,
        >,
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
        val currentUser = currentUserService.getRegisteredUserDetails()
        val buildEmail = updateEmailBuilder(propertyOwnership, updatedBullets)

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        currentUser.email?.let { email ->
            updateNotificationEmailService.sendEmail(email, buildEmail(currentUser.name, YOU, false))
        }

        if (actingLandlord is OrganisationalLandlord) {
            // TODO PDJB-1274: Also email the organisation's editors, and use each editor's full name instead of the organisation name
            // TODO PDJB-2415: Also email the organisation's contact email address
            updateNotificationEmailService
                .getLandlordRecipientAddresses(actingLandlord)
                .filter { it != currentUser.email }
                .forEach { address ->
                    updateNotificationEmailService.sendEmail(address, buildEmail(actingLandlord.name, currentUser.name, false))
                }
        }

        // TODO PDJB-1274: For organisational joint landlords, also email the organisation's editors
        // TODO PDJB-2415: For organisational joint landlords, also email the organisation's contact email address
        propertyOwnership.landlords.filter { it.id != actingLandlord.id }.forEach { landlord ->
            updateNotificationEmailService.sendEmailToLandlord(landlord, buildEmail(landlord.name, JOINT_LANDLORD, false))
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
            updateNotificationEmailService.sendEmailToLandlord(landlord, buildEmail(landlord.name, LETTING_AGENT, true))
        }
    }

    private fun updateEmailBuilder(
        propertyOwnership: PropertyOwnership,
        updatedBullets: List<String>,
    ): (recipientName: String, updater: String, updaterIsLettingAgent: Boolean) -> PropertyUpdateNotificationEmail {
        val prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        val propertyRecordUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id).toString()
        return { recipientName, updater, updaterIsLettingAgent ->
            PropertyUpdateNotificationEmail(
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

    fun sendUpdateWithLettingAgentRemovedEmails(
        propertyId: Long,
        updatedMessage: String,
        lettingAgentEmail: String,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        val actingLandlord = userToLandlordService.getCurrentLandlordForUser()
        val currentUser = currentUserService.getRegisteredUserDetails()
        val propertyRecordUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id).toString()

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        currentUser.email?.let { email ->
            lettingAgentRemovedEmailService.sendEmail(
                email,
                PropertyUpdateWithLettingAgentRemovedConfirmation(
                    name = currentUser.name,
                    propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                    updatedMessage = updatedMessage,
                    lettingAgentEmail = lettingAgentEmail,
                    propertyRecordUrl = propertyRecordUrl,
                ),
            )
        }
        // TODO: PDJB-1274: Update emails to account for other users in the org

        val otherLandlords = propertyOwnership.landlords.filter { it.id != actingLandlord.id }
        otherLandlords.forEach { landlord ->
            jointLandlordLettingAgentRemovedEmailService.sendEmailToLandlord(
                landlord,
                JointLandlordPropertyUpdateWithLettingAgentRemovedNotification(
                    recipientName = landlord.name,
                    propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                    updatedMessage = updatedMessage,
                    lettingAgentEmail = lettingAgentEmail,
                    propertyRecordUrl = propertyRecordUrl,
                ),
            )
        }
    }
}
