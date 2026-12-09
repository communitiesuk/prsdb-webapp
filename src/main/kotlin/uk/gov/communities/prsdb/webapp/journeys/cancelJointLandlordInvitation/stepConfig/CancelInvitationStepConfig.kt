package uk.gov.communities.prsdb.webapp.journeys.cancelJointLandlordInvitation.stepConfig

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.journeys.AbstractInternalStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.cancelJointLandlordInvitation.CancelJointLandlordInvitationJourneyState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationCancellationCancellerEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationCancellationInviteeEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationCancellationOtherLandlordEmail
import uk.gov.communities.prsdb.webapp.services.AbsoluteUrlProvider
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.SwapToIndividualNudgeEmailService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService

@JourneyFrameworkComponent
class CancelInvitationStepConfig(
    private val jointLandlordInvitationService: JointLandlordInvitationService,
    private val swapToIndividualNudgeEmailService: SwapToIndividualNudgeEmailService,
    private val userToLandlordService: UserToLandlordService,
    private val currentUserService: CurrentUserService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val inviteeEmailSender: EmailNotificationService<JointLandlordInvitationCancellationInviteeEmail>,
    private val cancellerEmailSender: EmailNotificationService<JointLandlordInvitationCancellationCancellerEmail>,
    private val otherLandlordEmailSender: EmailNotificationService<JointLandlordInvitationCancellationOtherLandlordEmail>,
) : AbstractInternalStepConfig<Complete, CancelJointLandlordInvitationJourneyState>() {
    override fun mode(state: CancelJointLandlordInvitationJourneyState): Complete = Complete.COMPLETE

    override fun afterStepIsReached(state: CancelJointLandlordInvitationJourneyState) {
        val invitation = jointLandlordInvitationService.getPendingInvitationIfAuthorizedLandlord(state.invitationId)
        val propertyOwnership = invitation.registeredOwnership
        val propertyAddress = propertyOwnership.address.toMultiLineAddress()
        val propertyRecordUrl =
            absoluteUrlProvider.buildPropertyDetailsUri(state.propertyOwnershipId).toString()
        val prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()
        val cancellerLandlord = userToLandlordService.getCurrentLandlordForUser()

        // Cancel the invitation
        jointLandlordInvitationService.removeInvitation(invitation)
        swapToIndividualNudgeEmailService.sendNudgeEmailIfApplicable(propertyOwnership)

        // Store cancelled email in session for confirmation page
        jointLandlordInvitationService.addOrUpdateCancelledInvitationEmailInSession(state.invitedEmail)

        // Email the invitee
        inviteeEmailSender.sendEmail(
            state.invitedEmail,
            JointLandlordInvitationCancellationInviteeEmail(propertyAddress = propertyAddress, prn = prn),
        )

        // Email the canceller
        val currentUser = currentUserService.getRegisteredUserDetails()
        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        cancellerEmailSender.sendEmail(
            currentUser.email.orAdsUserSentinel(),
            JointLandlordInvitationCancellationCancellerEmail(
                recipientName = currentUser.name,
                invitedEmail = state.invitedEmail,
                propertyAddress = propertyAddress,
                propertyRecordUrl = propertyRecordUrl,
                prn = prn,
            ),
        )
        // TODO: PDJB-1274: Update emails to account for other users in the org

        // Email the other landlords
        propertyOwnership.landlords
            .filterNot { cancellerLandlord.id == it.id }
            .forEach {
                otherLandlordEmailSender.sendEmailToLandlord(
                    it,
                    JointLandlordInvitationCancellationOtherLandlordEmail(
                        recipientName = it.name,
                        invitedEmail = state.invitedEmail,
                        propertyAddress = propertyAddress,
                        propertyRecordUrl = propertyRecordUrl,
                        prn = prn,
                    ),
                )
            }
    }

    override fun resolveNextDestination(
        state: CancelJointLandlordInvitationJourneyState,
        defaultDestination: Destination,
    ): Destination {
        state.deleteJourney()
        return defaultDestination
    }
}

@JourneyFrameworkComponent
class CancelInvitationStep(
    stepConfig: CancelInvitationStepConfig,
) : JourneyStep.InternalStep<Complete, CancelJointLandlordInvitationJourneyState>(stepConfig)
