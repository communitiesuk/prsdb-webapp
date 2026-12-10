package uk.gov.communities.prsdb.webapp.services

import kotlinx.serialization.json.Json
import org.springframework.beans.factory.annotation.Value
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbScanProcessingService
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.database.entity.SavedJourneyState
import uk.gov.communities.prsdb.webapp.database.entity.VirusScanCallback
import uk.gov.communities.prsdb.webapp.database.repository.LandlordRepository
import uk.gov.communities.prsdb.webapp.database.repository.LettingAgentAccessRepository
import uk.gov.communities.prsdb.webapp.database.repository.OrganisationalLandlordUserRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipRepository
import uk.gov.communities.prsdb.webapp.database.repository.SavedJourneyStateRepository
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper.Companion.sendNotificationAndLogFailures
import uk.gov.communities.prsdb.webapp.helpers.TransactionHelper.Companion.runAfterTransactionCommits
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.helpers.extensions.savedJourneyStateExtensions.SavedJourneyStateExtensions.Companion.getPropertyRegistrationMultiLineAddress
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LettingAgentVirusScanUnsuccessfulEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.VirusScanUnsuccessfulEmail
import uk.gov.communities.prsdb.webapp.services.EmailNotificationData.IncompletePropertyEmailNotification
import uk.gov.communities.prsdb.webapp.services.EmailNotificationData.OwnerEmailNotification
import uk.gov.communities.prsdb.webapp.services.EmailNotificationData.VirusMonitoringEmailNotification

@PrsdbScanProcessingService
class VirusNotificationEmailHandler(
    private val emailNotificationService: EmailNotificationService<EmailTemplateModel>,
    private val propertyOwnershipRepository: PropertyOwnershipRepository,
    private val landlordRepository: LandlordRepository,
    private val lettingAgentAccessRepository: LettingAgentAccessRepository,
    private val organisationalLandlordUserRepository: OrganisationalLandlordUserRepository,
    private val savedJourneyStateRepository: SavedJourneyStateRepository,
    private val landlordUserEmailService: LandlordUserEmailService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    @Value("\${notify.support-email}") private val virusMonitoringEmail: String,
) {
    fun handleCallback(callback: VirusScanCallback) =
        when (val callbackData = Json.decodeFromString<EmailNotificationData>(callback.encodedCallbackData)) {
            is OwnerEmailNotification -> sendAlertToOwners(callbackData)
            is VirusMonitoringEmailNotification -> sendAlertToMonitoringTeam(callbackData)
            is IncompletePropertyEmailNotification -> sendAlertForIncompleteProperty(callbackData)
        }

    private fun sendAlertToOwners(
        notification: OwnerEmailNotification,
        monitoringEmailAddress: String? = null,
    ) {
        val ownership = getPropertyOwnership(notification.propertyOwnershipId)
        val buildEmail = { recipientName: String ->
            buildAlertEmail(recipientName, notification.certificateType, ownership.address.toMultiLineAddress())
        }

        if (monitoringEmailAddress != null) {
            sendEmailAfterCommit(monitoringEmailAddress, buildEmail(MONITORING_RECIPIENT_NAME))
        } else {
            // TODO PDJB-1274: For organisational landlords, also email the organisation's editors
            ownership.landlords.forEach { landlord ->
                emailNotificationService.getLandlordRecipientAddresses(landlord).forEach { recipientAddress ->
                    sendEmailAfterCommit(recipientAddress, buildEmail(landlord.name))
                }
            }

            lettingAgentAccessRepository
                .findByPropertyOwnershipId(ownership.id)
                ?.takeIf { PropertyOwnershipService.hasLettingAgent(ownership, it) }
                ?.let { lettingAgentAccess ->
                    sendEmailAfterCommit(
                        lettingAgentAccess.invitedEmail,
                        LettingAgentVirusScanUnsuccessfulEmail(
                            certificateType = certificateDescriptionForBody(notification.certificateType),
                            propertyAddress = ownership.address.toMultiLineAddress(),
                        ),
                    )
                }
        }
    }

    private fun sendAlertForIncompleteProperty(
        notification: IncompletePropertyEmailNotification,
        monitoringEmailAddress: String? = null,
    ) {
        val savedJourneyState =
            findSavedJourneyState(notification)
                ?: throw IllegalStateException("No saved journey state found for journeyId: ${notification.journeyId}")
        val userDetails = landlordUserEmailService.getUserDetailsByBaseUserId(savedJourneyState.user.id)
        val buildEmail = { recipientName: String ->
            buildAlertEmail(recipientName, notification.certificateType, savedJourneyState.getPropertyRegistrationMultiLineAddress())
        }

        if (monitoringEmailAddress != null) {
            sendEmailAfterCommit(monitoringEmailAddress, buildEmail(MONITORING_RECIPIENT_NAME))
        } else {
            // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
            sendEmailAfterCommit(userDetails.email.orAdsUserSentinel(), buildEmail(userDetails.name))
        }
    }

    private fun findSavedJourneyState(notification: IncompletePropertyEmailNotification): SavedJourneyState? {
        // TODO PDJB-1919: The findByJourneyIdAndUser_Id call can be inlined as notification.userId != null will always be true
        // then we can remove findSavedJourneyState
        if (notification.userId != null) {
            return savedJourneyStateRepository.findByJourneyIdAndUser_Id(notification.journeyId, notification.userId)
        }

        // TODO PDJB-1919: Remove this fallback code (the rest of this method) once all saved notifications have a userId
        val landlord =
            landlordRepository.findById(notification.landlordId).orElse(null)
                ?: throw IllegalStateException("No landlord found for id: ${notification.landlordId}")
        val baseUserIds =
            when (landlord) {
                is IndividualLandlord -> {
                    listOf(landlord.baseUser.id)
                }

                is OrganisationalLandlord -> {
                    organisationalLandlordUserRepository.findByOrganisationalLandlord(landlord).map { it.baseUser.id }
                }

                else -> {
                    throw IllegalStateException("Unexpected landlord type for id ${landlord.id}: ${landlord.landlordType}")
                }
            }
        return savedJourneyStateRepository.findFirstByJourneyIdAndUser_IdIn(notification.journeyId, baseUserIds)
    }

    private fun sendAlertToMonitoringTeam(notification: VirusMonitoringEmailNotification) =
        when (val internalNotification = notification.internalEmailData) {
            is OwnerEmailNotification -> {
                sendAlertToOwners(internalNotification, virusMonitoringEmail)
            }

            is IncompletePropertyEmailNotification -> {
                sendAlertForIncompleteProperty(internalNotification, virusMonitoringEmail)
            }

            is VirusMonitoringEmailNotification -> {
                throw IllegalStateException("A monitoring email cannot be about a monitoring email")
            }
        }

    private fun getPropertyOwnership(id: Long): PropertyOwnership =
        propertyOwnershipRepository.findById(id).orElseThrow {
            IllegalStateException("No property ownership found for id: $id")
        }

    private fun sendEmailAfterCommit(
        recipientAddress: String,
        email: EmailTemplateModel,
    ) = runAfterTransactionCommits {
        sendNotificationAndLogFailures("a virus scan unsuccessful email") {
            emailNotificationService.sendEmail(recipientAddress, email)
        }
    }

    private fun buildAlertEmail(
        recipientName: String,
        certificateType: CertificateType,
        multiLineAddress: String,
    ): VirusScanUnsuccessfulEmail =
        VirusScanUnsuccessfulEmail(
            recipientName = recipientName,
            certificateType = certificateDescriptionForBody(certificateType),
            propertyAddress = multiLineAddress,
            dashboardUrl = absoluteUrlProvider.buildLandlordDashboardUri().toString(),
        )

    private fun certificateDescriptionForBody(category: CertificateType): String =
        when (category) {
            CertificateType.GasSafetyCert -> "Gas safety certificate"
            CertificateType.Eicr -> "EICR"
            CertificateType.Eic -> "EIC"
        }

    companion object {
        // The monitoring team's copy is generic, so it doesn't name a landlord who may not have uploaded the file
        private const val MONITORING_RECIPIENT_NAME = "landlord"
    }
}
