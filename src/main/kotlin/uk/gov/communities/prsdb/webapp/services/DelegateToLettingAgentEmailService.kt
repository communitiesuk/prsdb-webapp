package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper.Companion.sendNotificationAndLogFailures
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.CancelDelegationJointLandlordNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.CancelDelegationLandlordConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.CancelDelegationLettingAgentNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.DelegateToLettingAgentConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.DelegateToLettingAgentInvitationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.DelegateToLettingAgentInvitationWithDeadlineEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordDelegateToLettingAgentNotificationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.CancelDelegationLandlordConfirmationLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.DelegateToLettingAgentConfirmationLetter
import java.util.UUID

@PrsdbWebService
class DelegateToLettingAgentEmailService(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val cancelLettingAgentNotificationEmailService: EmailNotificationService<CancelDelegationLettingAgentNotificationEmail>,
    private val invitationEmailService: EmailNotificationService<DelegateToLettingAgentInvitationEmail>,
    private val invitationWithDeadlineEmailService: EmailNotificationService<DelegateToLettingAgentInvitationWithDeadlineEmail>,
    private val emailOrLetterNotificationService: EmailOrLetterNotificationService,
    private val currentUserService: CurrentUserService,
) {
    fun sendDelegationEmailOrLetterToLandlords(
        propertyOwnershipId: Long,
        invitedLettingAgentEmail: String,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyOwnershipId)
        val actingLandlord = userToLandlordService.getCurrentLandlordForUser()
        val currentUser = currentUserService.getRegisteredUserDetails()
        val propertyRecordUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id).toString()
        val propertyAddress = propertyOwnership.address.toMultiLineAddress()
        val prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()

        sendNotificationAndLogFailures(
            "the delegate-to-letting-agent confirmation for property ownership ${propertyOwnership.id}",
        ) {
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = currentUser.name,
                emailAddress = currentUser.email,
                postalAddress = currentUser.address,
                buildEmail = {
                    DelegateToLettingAgentConfirmationEmail(
                        recipientName = currentUser.name,
                        propertyAddress = propertyAddress,
                        prn = prn,
                        lettingAgentEmail = invitedLettingAgentEmail,
                        propertyRecordUrl = propertyRecordUrl,
                    )
                },
                buildLetter = {
                    DelegateToLettingAgentConfirmationLetter(
                        recipientName = currentUser.name,
                        updater = PropertyUpdater.YOU,
                        propertyAddress = propertyAddress,
                        prn = prn,
                        lettingAgentEmail = invitedLettingAgentEmail,
                    )
                },
            )
        }
        // TODO: PDJB-1274: Update emails to account for other users in the org

        propertyOwnership.otherLandlordsTo(actingLandlord).forEach { landlord ->
            sendNotificationAndLogFailures(
                "the delegate-to-letting-agent joint landlord notification for property ownership ${propertyOwnership.id}",
            ) {
                emailOrLetterNotificationService.sendEmailOrLetterToLandlord(
                    landlord,
                    buildEmail = {
                        JointLandlordDelegateToLettingAgentNotificationEmail(
                            recipientName = landlord.name,
                            propertyAddress = propertyAddress,
                            lettingAgentEmail = invitedLettingAgentEmail,
                            propertyRecordUrl = propertyRecordUrl,
                            prn = prn,
                        )
                    },
                    buildLetter = {
                        DelegateToLettingAgentConfirmationLetter(
                            recipientName = landlord.name,
                            updater = PropertyUpdater.JOINT_LANDLORD,
                            propertyAddress = propertyAddress,
                            prn = prn,
                            lettingAgentEmail = invitedLettingAgentEmail,
                        )
                    },
                )
            }
        }
    }

    fun sendDelegationEmailToLettingAgent(
        propertyOwnership: PropertyOwnership,
        lettingAgentEmail: String,
        deadlineDate: String? = null,
        invitationToken: UUID,
    ) {
        val invitationLink = absoluteUrlProvider.buildLettingAgentPropertyDetailsUri(invitationToken).toString()

        if (deadlineDate != null) {
            invitationWithDeadlineEmailService.sendEmail(
                lettingAgentEmail,
                DelegateToLettingAgentInvitationWithDeadlineEmail(
                    propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                    registrationNumber =
                        RegistrationNumberDataModel
                            .fromRegistrationNumber(
                                propertyOwnership.registrationNumber,
                            ).toString(),
                    invitationLink = invitationLink,
                    deadlineDate = deadlineDate,
                    singleLineAddress = propertyOwnership.address.singleLineAddress,
                ),
            )
        } else {
            invitationEmailService.sendEmail(
                lettingAgentEmail,
                DelegateToLettingAgentInvitationEmail(
                    propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                    registrationNumber =
                        RegistrationNumberDataModel
                            .fromRegistrationNumber(
                                propertyOwnership.registrationNumber,
                            ).toString(),
                    invitationLink = invitationLink,
                    singleLineAddress = propertyOwnership.address.singleLineAddress,
                ),
            )
        }
    }

    fun sendCancellationEmails(
        propertyOwnership: PropertyOwnership,
        lettingAgentEmail: String,
    ) {
        val actingLandlord = userToLandlordService.getCurrentLandlordForUser()
        val currentUser = currentUserService.getRegisteredUserDetails()
        val propertyAddress = propertyOwnership.address.toMultiLineAddress()
        val prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        val propertyRecordUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id).toString()

        sendNotificationAndLogFailures(
            "the cancel-delegation confirmation for property ownership ${propertyOwnership.id}",
        ) {
            emailOrLetterNotificationService.sendEmailOrLetter(
                recipientName = currentUser.name,
                emailAddress = currentUser.email,
                postalAddress = currentUser.address,
                buildEmail = {
                    CancelDelegationLandlordConfirmationEmail(
                        landlordName = currentUser.name,
                        propertyAddress = propertyAddress,
                        prn = prn,
                        lettingAgentEmail = lettingAgentEmail,
                        propertyRecordUrl = propertyRecordUrl,
                    )
                },
                buildLetter = {
                    CancelDelegationLandlordConfirmationLetter(
                        recipientName = currentUser.name,
                        updater = PropertyUpdater.YOU,
                        propertyAddress = propertyAddress,
                        prn = prn,
                        lettingAgentEmail = lettingAgentEmail,
                    )
                },
            )
        }
        // TODO: PDJB-1274: Update emails to account for other users in the org

        propertyOwnership.otherLandlordsTo(actingLandlord).forEach { jointLandlord ->
            sendNotificationAndLogFailures(
                "the cancel-delegation joint landlord notification for property ownership ${propertyOwnership.id}",
            ) {
                emailOrLetterNotificationService.sendEmailOrLetterToLandlord(
                    jointLandlord,
                    buildEmail = {
                        CancelDelegationJointLandlordNotificationEmail(
                            jointLandlordName = jointLandlord.name,
                            propertyAddress = propertyAddress,
                            lettingAgentEmail = lettingAgentEmail,
                            propertyRecordUrl = propertyRecordUrl,
                            prn = prn,
                        )
                    },
                    buildLetter = {
                        CancelDelegationLandlordConfirmationLetter(
                            recipientName = jointLandlord.name,
                            updater = PropertyUpdater.JOINT_LANDLORD,
                            propertyAddress = propertyAddress,
                            prn = prn,
                            lettingAgentEmail = lettingAgentEmail,
                        )
                    },
                )
            }
        }

        sendLettingAgentCancellationEmail(propertyOwnership, lettingAgentEmail)
    }

    fun sendLettingAgentCancellationEmail(
        propertyOwnership: PropertyOwnership,
        lettingAgentEmail: String,
    ) {
        cancelLettingAgentNotificationEmailService.sendEmail(
            lettingAgentEmail,
            CancelDelegationLettingAgentNotificationEmail(
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                singleLineAddress = propertyOwnership.address.singleLineAddress,
            ),
        )
    }
}
