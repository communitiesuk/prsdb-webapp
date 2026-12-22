package uk.gov.communities.prsdb.webapp.services

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.EMAILS_INTERNAL_AUDIT
import uk.gov.communities.prsdb.webapp.database.entity.LettingAgentAccess
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateConfirmationBefore2465
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdateWithLettingAgentRemovedConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater

@PrsdbWebService
class PropertyUpdateEmailService(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val updateEmailService: EmailNotificationService<PropertyUpdateConfirmation>,
    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    private val updateEmailServiceBefore2465: EmailNotificationService<PropertyUpdateConfirmationBefore2465>,
    private val lettingAgentRemovedEmailService: EmailNotificationService<PropertyUpdateWithLettingAgentRemovedConfirmation>,
    private val currentUserService: CurrentUserService,
    private val userToOrgLandlordUserService: UserToOrgLandlordUserService,
    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    private val featureFlagManager: FeatureFlagManager,
) {
    fun sendUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        // TODO PDJB-2468: Remove this check when the EMAILS_INTERNAL_AUDIT flag is removed
        if (!featureFlagManager.checkFeature(EMAILS_INTERNAL_AUDIT)) {
            sendUpdateEmailsBefore2465(propertyId, updatedBullets)
            return
        }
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
        val lettingAgentAccess = propertyOwnershipService.getLettingAgentAccess(propertyId)
        val currentUser = currentUserService.getRegisteredUserDetails()
        val actingOrgLandlordUser =
            if (actingLandlord is OrganisationalLandlord) {
                userToOrgLandlordUserService.getOrganisationalLandlordUserForCurrentUser()
            } else {
                null
            }

        val updater =
            PropertyNotificationMatrix.Updater.getUpdaterFromCurrentRegisteredLandlord(
                actingLandlord,
                actingOrgLandlordUser,
                currentUser,
            )

        PropertyNotificationMatrix
            .getRecipients(updater, propertyOwnership, lettingAgentAccess, {
                defaultRecipients()
                andLettingAgents()
            })
            .forEach { (recipientType, recipient) ->
                updateEmailService.sendEmail(
                    recipient.email,
                    buildUpdateEmail(
                        propertyOwnership = propertyOwnership,
                        updatedBullets = updatedBullets,
                        recipientName = recipient.name,
                        displayedUpdater = PropertyNotificationMatrix.getDisplayedUpdater(updater, recipientType),
                        showResponsibleInset = false,
                        lettingAgentAccess = lettingAgentAccess,
                        useLettingAgentLink = recipientType == PropertyNotificationMatrix.RecipientType.LETTING_AGENT_NOT_YOU,
                    ),
                )
            }
    }

    private fun sendLettingAgentUpdateEmails(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        // TODO PDJB-2468: Remove this check when the EMAILS_INTERNAL_AUDIT flag is removed
        if (!featureFlagManager.checkFeature(EMAILS_INTERNAL_AUDIT)) {
            sendLettingAgentUpdateEmailsBefore2465(propertyId, updatedBullets)
            return
        }
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        val lettingAgentAccess =
            propertyOwnershipService.getLettingAgentAccess(propertyId)
                ?: throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No letting agent was found for the update to property ownership $propertyId",
                )

        val updater = PropertyNotificationMatrix.Updater.getUpdaterFromLettingAgentAccess(lettingAgentAccess)

        PropertyNotificationMatrix
            .getRecipients(updater, propertyOwnership, lettingAgentAccess)
            .forEach { (recipientType, recipient) ->
                updateEmailService.sendEmail(
                    recipient.email,
                    buildUpdateEmail(
                        propertyOwnership = propertyOwnership,
                        updatedBullets = updatedBullets,
                        recipientName = recipient.name,
                        displayedUpdater = PropertyNotificationMatrix.getDisplayedUpdater(updater, recipientType),
                        showResponsibleInset = recipientType != PropertyNotificationMatrix.RecipientType.YOURSELF,
                        lettingAgentAccess = lettingAgentAccess,
                        useLettingAgentLink = recipientType == PropertyNotificationMatrix.RecipientType.YOURSELF,
                    ),
                )
            }
    }

    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    private fun sendUpdateEmailsBefore2465(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        val actingLandlord = userToLandlordService.getCurrentLandlordForUserOrNull()
        if (actingLandlord == null) {
            if (propertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyId)) {
                sendLettingAgentUpdateEmailsBefore2465(propertyId, updatedBullets)
                return
            }
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No acting landlord was found for the update to property ownership $propertyId",
            )
        }
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        val currentUser = currentUserService.getRegisteredUserDetails()

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        updateEmailServiceBefore2465.sendEmail(
            currentUser.email.orAdsUserSentinel(),
            buildUpdateEmailBefore2465(
                propertyOwnership = propertyOwnership,
                updatedBullets = updatedBullets,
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
            updateEmailServiceBefore2465.sendEmailToLandlord(
                landlord,
                buildUpdateEmailBefore2465(
                    propertyOwnership = propertyOwnership,
                    updatedBullets = updatedBullets,
                    recipientName = landlord.name,
                    updater = PropertyUpdater.JOINT_LANDLORD,
                ),
            )
        }
    }

    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    private fun sendLettingAgentUpdateEmailsBefore2465(
        propertyId: Long,
        updatedBullets: List<String>,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyId)
        // TODO PDJB-2422: Also send the letting agent a copy of the update they made
        // TODO PDJB-1274: For organisational landlords, address each admin by their full name instead of the organisation name
        // TODO PDJB-1274: For organisational landlords, also email the organisation's editors, addressing each by their full name
        // TODO PDJB-2415: For organisational landlords, also email the organisation's contact email address
        propertyOwnership.landlords.forEach { landlord ->
            updateEmailServiceBefore2465.sendEmailToLandlord(
                landlord,
                buildUpdateEmailBefore2465(
                    propertyOwnership = propertyOwnership,
                    updatedBullets = updatedBullets,
                    recipientName = landlord.name,
                    updater = PropertyUpdater.LETTING_AGENT,
                ),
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
        recipientName: String?,
        displayedUpdater: String,
        showResponsibleInset: Boolean,
        lettingAgentAccess: LettingAgentAccess?,
        useLettingAgentLink: Boolean,
    ) = PropertyUpdateConfirmation(
        recipientName = recipientName,
        singleLineAddress = propertyOwnership.address.singleLineAddress,
        propertyAddress = propertyOwnership.address.toMultiLineAddress(),
        prn = propertyOwnership.prn(),
        displayedUpdater = displayedUpdater,
        showResponsibleInset = showResponsibleInset,
        updatedBullets = updatedBullets,
        propertyRecordUrl =
            if (useLettingAgentLink) {
                lettingAgentPropertyRecordUrl(checkNotNull(lettingAgentAccess) { "No letting agent access to link to" })
            } else {
                propertyOwnership.propertyRecordUrl()
            },
    )

    // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
    private fun buildUpdateEmailBefore2465(
        propertyOwnership: PropertyOwnership,
        updatedBullets: List<String>,
        recipientName: String,
        updater: PropertyUpdater,
    ) = PropertyUpdateConfirmationBefore2465(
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

    private fun lettingAgentPropertyRecordUrl(lettingAgentAccess: LettingAgentAccess) =
        absoluteUrlProvider.buildLettingAgentPropertyDetailsUri(lettingAgentAccess.token).toString()
}
