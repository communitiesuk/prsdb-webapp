package uk.gov.communities.prsdb.webapp.journeys.switchToIndividual.stepConfig

import jakarta.servlet.http.HttpSession
import jakarta.transaction.Transactional
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.constants.SWITCHED_TO_INDIVIDUAL_PROPERTY_ID
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.journeys.AbstractInternalStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.journeys.switchToIndividual.SwitchToIndividualJourneyState
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationCancellationInviteeEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.SwitchToIndividualConfirmationEmail
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService

@JourneyFrameworkComponent
class CompleteSwitchToIndividualStepConfig(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val jointLandlordInvitationService: JointLandlordInvitationService,
    private val inviteCancellationEmailSender: EmailNotificationService<JointLandlordInvitationCancellationInviteeEmail>,
    private val switchToIndividualConfirmationEmailSender: EmailNotificationService<SwitchToIndividualConfirmationEmail>,
    private val currentUserService: CurrentUserService,
    private val session: HttpSession,
) : AbstractInternalStepConfig<Complete, SwitchToIndividualJourneyState>() {
    override fun mode(state: SwitchToIndividualJourneyState): Complete = Complete.COMPLETE

    @Transactional
    override fun afterStepIsReached(state: SwitchToIndividualJourneyState) {
        val propertyOwnershipId = state.propertyOwnershipId
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyOwnershipId)

        if (propertyOwnership.landlords.size > 1) {
            throw PrsdbWebException("Cannot switch to individual: property $propertyOwnershipId has more than one landlord")
        }

        val pendingInvitations = jointLandlordInvitationService.getPendingInvitations(propertyOwnership)
        val propertyAddress = propertyOwnership.address.toMultiLineAddress()
        val prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()

        val currentUser = currentUserService.getRegisteredUserDetails()

        propertyOwnershipService.markAsNotJointLandlord(propertyOwnership)
        jointLandlordInvitationService.removeInvitations(pendingInvitations)

        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        switchToIndividualConfirmationEmailSender.sendEmail(
            currentUser.email.orAdsUserSentinel(),
            SwitchToIndividualConfirmationEmail(landlordName = currentUser.name, propertyAddress = propertyAddress, prn = prn),
        )

        for (invitation in pendingInvitations) {
            inviteCancellationEmailSender.sendEmail(
                invitation.invitedEmail,
                JointLandlordInvitationCancellationInviteeEmail(propertyAddress = propertyAddress, prn = prn),
            )
        }

        session.setAttribute(SWITCHED_TO_INDIVIDUAL_PROPERTY_ID, propertyOwnershipId)
    }

    override fun resolveNextDestination(
        state: SwitchToIndividualJourneyState,
        defaultDestination: Destination,
    ): Destination {
        state.deleteJourney()
        return defaultDestination
    }
}

@JourneyFrameworkComponent
class CompleteSwitchToIndividualStep(
    stepConfig: CompleteSwitchToIndividualStepConfig,
) : JourneyStep.InternalStep<Complete, SwitchToIndividualJourneyState>(stepConfig)
