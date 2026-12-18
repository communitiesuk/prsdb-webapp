package uk.gov.communities.prsdb.webapp.services

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

data class PropertyUpdateLetterDetails(
    val recipientName: String,
    val updater: PropertyUpdater,
    val propertyAddress: String,
    val prn: String,
)

// TODO PDJB-2510 part 2: Rename to PropertyUpdateNotificationService (and its send*Emails methods) now it also sends letters
@PrsdbWebService
class PropertyUpdateEmailService(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val updateEmailService: EmailNotificationService<PropertyUpdateConfirmation>,
    private val lettingAgentRemovedEmailService: EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>,
    private val currentUserService: CurrentUserService,
    private val letterNotificationService: LetterNotificationService<LetterTemplateModel>,
) {
    // When buildAdsLetter is given, landlords with no email address (ADS users) are sent that letter instead of an email
    fun sendUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
    ) = sendUpdateEmails(propertyId, updatedBullets, null)

    fun sendUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
        buildAdsLetter: ((PropertyUpdateLetterDetails) -> LetterTemplateModel)?,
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

        if (buildAdsLetter != null && currentUser.email == null) {
            sendAdsLetter(actingLandlord, currentUser.name, PropertyUpdater.YOU, propertyOwnership, buildAdsLetter)
        } else {
            // TODO PDJB-1952: Decide whether ADS users receive the updates that don't supply buildAdsLetter by letter or not at all.
            updateEmailService.sendEmail(
                currentUser.email.orAdsUserSentinel(),
                buildUpdateEmail(
                    propertyOwnership = propertyOwnership,
                    updatedBullets = updatedBullets,
                    recipientName = currentUser.name,
                    updater = PropertyUpdater.YOU,
                ),
            )
        }
        // TODO PDJB-1274: When an organisation member makes the update, also email the organisation's other admins,
        //  addressing each by their full name and with the updater's name as who made the update
        // TODO PDJB-1274: When an organisation member makes the update, also email the organisation's editors,
        //  addressing each by their full name and with the updater's name as who made the update
        // TODO PDJB-2415: When an organisation member makes the update, also email the organisation's contact email address

        // TODO PDJB-1274: For organisational joint landlords, address each admin by their full name instead of the organisation name
        // TODO PDJB-1274: For organisational joint landlords, also email the organisation's editors, addressing each by their full name
        // TODO PDJB-2415: For organisational joint landlords, also email the organisation's contact email address
        val otherLandlords = propertyOwnership.landlords.filter { it.id != actingLandlord.id }
        otherLandlords.forEach { landlord ->
            sendUpdateNotificationToJointLandlord(landlord, propertyOwnership, updatedBullets, buildAdsLetter)
        }
    }

    private fun sendLettingAgentUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        // TODO PDJB-2422: Also send the letting agent a copy of the update they made
        // TODO PDJB-1274: For organisational landlords, address each admin by their full name instead of the organisation name
        // TODO PDJB-1274: For organisational landlords, also email the organisation's editors, addressing each by their full name
        // TODO PDJB-2415: For organisational landlords, also email the organisation's contact email address
        propertyOwnership.landlords.forEach { landlord ->
            updateEmailService.sendEmailToLandlord(
                landlord,
                buildUpdateEmail(
                    propertyOwnership = propertyOwnership,
                    updatedBullets = updatedBullets,
                    recipientName = landlord.name,
                    updater = PropertyUpdater.LETTING_AGENT,
                ),
            )
        }
    }

    private fun sendUpdateNotificationToJointLandlord(
        landlord: Landlord,
        propertyOwnership: PropertyOwnership,
        updatedBullets: List<String>,
        buildAdsLetter: ((PropertyUpdateLetterDetails) -> LetterTemplateModel)?,
    ) {
        if (buildAdsLetter != null && landlord.hasNoEmail()) {
            sendAdsLetter(landlord, landlord.name, PropertyUpdater.JOINT_LANDLORD, propertyOwnership, buildAdsLetter)
        } else {
            updateEmailService.sendEmailToLandlord(
                landlord,
                buildUpdateEmail(
                    propertyOwnership = propertyOwnership,
                    updatedBullets = updatedBullets,
                    recipientName = landlord.name,
                    updater = PropertyUpdater.JOINT_LANDLORD,
                ),
            )
        }
    }

    private fun sendAdsLetter(
        landlord: Landlord,
        recipientName: String,
        updater: PropertyUpdater,
        propertyOwnership: PropertyOwnership,
        buildAdsLetter: (PropertyUpdateLetterDetails) -> LetterTemplateModel,
    ) {
        NotificationHelper.sendNotificationAndLogFailures(
            "the property update letter to landlord ${landlord.id} for property ownership ${propertyOwnership.id}",
        ) {
            letterNotificationService.sendLetter(
                LetterAddressDataModel.fromNameAndAddress(recipientName, AddressDataModel.fromAddress(landlord.address)),
                buildAdsLetter(
                    PropertyUpdateLetterDetails(
                        recipientName = recipientName,
                        updater = updater,
                        propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                        prn = propertyOwnership.prn(),
                    ),
                ),
            )
        }
    }

    // Individual landlords with assisted digital support have no email address; organisations always have admin emails
    private fun Landlord.hasNoEmail() = this is IndividualLandlord && email == null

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
        val updatedBullets = listOf(updatedMessage)

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        lettingAgentRemovedEmailService.sendEmail(
            currentUser.email.orAdsUserSentinel(),
            buildLettingAgentRemovedEmail(
                propertyOwnership = propertyOwnership,
                updatedBullets = updatedBullets,
                lettingAgentEmail = lettingAgentEmail,
                recipientName = currentUser.name,
                updater = PropertyUpdater.YOU,
            ),
        )
        // TODO PDJB-1274: When an organisation member makes the update, also email the organisation's other admins,
        //  addressing each by their full name and with the updater's name as who made the update
        // TODO PDJB-1274: When an organisation member makes the update, also email the organisation's editors,
        //  addressing each by their full name and with the updater's name as who made the update
        // TODO PDJB-2415: When an organisation member makes the update, also email the organisation's contact email address

        // TODO PDJB-1274: For organisational joint landlords, address each admin by their full name instead of the organisation name
        // TODO PDJB-1274: For organisational joint landlords, also email the organisation's editors, addressing each by their full name
        // TODO PDJB-2415: For organisational joint landlords, also email the organisation's contact email address
        val otherLandlords = propertyOwnership.landlords.filter { it.id != actingLandlord.id }
        otherLandlords.forEach { landlord ->
            lettingAgentRemovedEmailService.sendEmailToLandlord(
                landlord,
                buildLettingAgentRemovedEmail(
                    propertyOwnership = propertyOwnership,
                    updatedBullets = updatedBullets,
                    lettingAgentEmail = lettingAgentEmail,
                    recipientName = landlord.name,
                    updater = PropertyUpdater.JOINT_LANDLORD,
                ),
            )
        }
    }

    private fun buildUpdateEmail(
        propertyOwnership: PropertyOwnership,
        updatedBullets: List<String>,
        recipientName: String,
        updater: PropertyUpdater,
    ) = PropertyUpdateConfirmation(
        recipientName = recipientName,
        singleLineAddress = propertyOwnership.address.singleLineAddress,
        propertyAddress = propertyOwnership.address.toMultiLineAddress(),
        prn = propertyOwnership.prn(),
        updater = updater,
        updatedBullets = updatedBullets,
        propertyRecordUrl = propertyOwnership.propertyRecordUrl(),
    )

    private fun buildLettingAgentRemovedEmail(
        propertyOwnership: PropertyOwnership,
        updatedBullets: List<String>,
        lettingAgentEmail: String,
        recipientName: String,
        updater: PropertyUpdater,
    ) = PropertyUpdateWithLettingAgentRemovedConfirmation(
        recipientName = recipientName,
        singleLineAddress = propertyOwnership.address.singleLineAddress,
        propertyAddress = propertyOwnership.address.toMultiLineAddress(),
        prn = propertyOwnership.prn(),
        updater = updater,
        updatedBullets = updatedBullets,
        lettingAgentEmail = lettingAgentEmail,
        propertyRecordUrl = propertyOwnership.propertyRecordUrl(),
    )

    private fun PropertyOwnership.prn() = RegistrationNumberDataModel.fromRegistrationNumber(registrationNumber).toString()

    private fun PropertyOwnership.propertyRecordUrl() = absoluteUrlProvider.buildPropertyDetailsUri(id).toString()
}
