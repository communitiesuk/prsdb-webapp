package uk.gov.communities.prsdb.webapp.journeys.acceptOrRejectJointLandlordInvitation.steps

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.acceptOrRejectJointLandlordInvitation.AcceptOrRejectJointLandlordInvitationJourneyState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NoInputFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationAcceptedEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationAcceptedOtherLandlordEmail
import uk.gov.communities.prsdb.webapp.services.AbsoluteUrlProvider
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService

@JourneyFrameworkComponent
class ConfirmYouAreALandlordForThisPropertyStepConfig(
    private val invitationService: JointLandlordInvitationService,
    private val userToLandlordService: UserToLandlordService,
    private val currentUserService: CurrentUserService,
    private val propertyOwnershipService: PropertyOwnershipService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val acceptedEmailSender: EmailNotificationService<JointLandlordInvitationAcceptedEmail>,
    private val otherLandlordEmailSender: EmailNotificationService<JointLandlordInvitationAcceptedOtherLandlordEmail>,
    private val featureFlagManager: FeatureFlagManager,
) : AbstractRequestableStepConfig<Complete, NoInputFormModel, AcceptOrRejectJointLandlordInvitationJourneyState>() {
    override val formModelClass = NoInputFormModel::class

    override fun getStepSpecificContent(state: AcceptOrRejectJointLandlordInvitationJourneyState): Map<String, Any?> {
        val invitation = invitationService.getInvitationForJourney(state.journeyId)

        val propertyAddress =
            invitation.registeredOwnership.address
                .toMultiLineAddress()
                .split("\n")

        val landlordRegistrationNumber = state.registeredLandlordRegistrationNumber

        return mapOf(
            "heading" to "acceptOrRejectJointLandlordInvitation.confirmLandlordForProperty.heading",
            "propertyAddress" to propertyAddress,
            "showSuccessBanner" to (landlordRegistrationNumber != null),
            "registrationNumber" to landlordRegistrationNumber,
        )
    }

    override fun chooseTemplate(state: AcceptOrRejectJointLandlordInvitationJourneyState) =
        "forms/confirmYouAreALandlordForThisPropertyForm"

    override fun mode(state: AcceptOrRejectJointLandlordInvitationJourneyState): Complete? =
        getFormModelFromStateOrNull(state)?.let { Complete.COMPLETE }

    // Re-check the user is not already on the property, as they may have been added while they were in the journey.
    override fun beforeAttemptingToReachStep(state: AcceptOrRejectJointLandlordInvitationJourneyState): Boolean =
        !state.isCurrentUserLandlordOnInvitedPropertyOwnership()

    override fun afterStepDataIsAdded(state: AcceptOrRejectJointLandlordInvitationJourneyState) {
        val token = invitationService.getInvitationTokenForJourneyIdFromSession(state.journeyId)

        val tokenIsValid = invitationService.getTokenIsValid(token)
        state.tokenIsValid = tokenIsValid

        if (tokenIsValid) {
            val invitation = invitationService.getInvitationForJourney(state.journeyId)
            val propertyOwnership = invitation.registeredOwnership
            val landlord = userToLandlordService.getCurrentLandlordForUser()
            val landlordReactivated = !landlord.isActive

            propertyOwnershipService.addLandlordToPropertyOwnership(propertyOwnership.id, landlord)

            invitationService.storeLastAcceptedPropertyInSession(
                propertyOwnership.address.toMultiLineAddress(),
                propertyOwnership.id,
            )
            invitationService.setLandlordReactivatedByLastAcceptance(landlordReactivated)

            sendAcceptanceEmails(propertyOwnership, landlord, landlordReactivated)
        }
    }

    private fun sendAcceptanceEmails(
        propertyOwnership: PropertyOwnership,
        acceptingLandlord: Landlord,
        landlordReactivated: Boolean,
    ) {
        val propertyAddress = propertyOwnership.address.toMultiLineAddress()
        val propertyRecordUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id).toString()
        val propertyRegistrationNumber =
            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString()

        val currentUser = currentUserService.getRegisteredUserDetails()
        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        acceptedEmailSender.sendEmail(
            currentUser.email.orAdsUserSentinel(),
            JointLandlordInvitationAcceptedEmail(
                recipientName = currentUser.name,
                propertyAddress = propertyAddress,
                propertyRecordUrl = propertyRecordUrl,
                propertyRegistrationNumber = propertyRegistrationNumber,
                // TODO PDJB-2149: Remove the ACTIVE_INACTIVE check when the flag is removed
                landlordReactivated = featureFlagManager.checkFeature(ACTIVE_INACTIVE) && landlordReactivated,
            ),
        )
        // TODO: PDJB-1274: Send emails to other members of the org

        propertyOwnership.landlords
            .filter { it.id != acceptingLandlord.id }
            .forEach { landlord ->
                otherLandlordEmailSender.sendEmailToLandlord(
                    landlord,
                    JointLandlordInvitationAcceptedOtherLandlordEmail(
                        recipientName = landlord.name,
                        inviteeName = acceptingLandlord.name,
                        propertyAddress = propertyAddress,
                        propertyRecordUrl = propertyRecordUrl,
                        prn = propertyRegistrationNumber,
                    ),
                )
            }
    }
}

@JourneyFrameworkComponent
final class ConfirmYouAreALandlordForThisPropertyStep(
    stepConfig: ConfirmYouAreALandlordForThisPropertyStepConfig,
) : RequestableStep<Complete, NoInputFormModel, AcceptOrRejectJointLandlordInvitationJourneyState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "confirm-landlord-for-property"
    }
}
