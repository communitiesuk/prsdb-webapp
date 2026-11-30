package uk.gov.communities.prsdb.webapp.journeys.acceptOrRejectJointLandlordInvitation.steps

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator.RedirectingStepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.acceptOrRejectJointLandlordInvitation.AcceptOrRejectJointLandlordInvitationJourneyState
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NoInputFormModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.services.UserRolesService

@JourneyFrameworkComponent
class CheckUserRoleStepConfig(
    private val userRolesService: UserRolesService,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) : AbstractRequestableStepConfig<UserRoleStatus, NoInputFormModel, AcceptOrRejectJointLandlordInvitationJourneyState>() {
    override val formModelClass = NoInputFormModel::class

    override fun getStepLifecycleOrchestrator(journeyStep: JourneyStep<*, *, *>) = RedirectingStepLifecycleOrchestrator(journeyStep)

    override fun getStepSpecificContent(state: AcceptOrRejectJointLandlordInvitationJourneyState): Map<String, Any?> = emptyMap()

    override fun chooseTemplate(state: AcceptOrRejectJointLandlordInvitationJourneyState): String = ""

    override fun mode(state: AcceptOrRejectJointLandlordInvitationJourneyState) =
        when (state.userIsLandlord) {
            true -> {
                if (state.propertyOwnershipIdUserIsAlreadyLandlordOn != null) {
                    UserRoleStatus.USER_IS_ALREADY_LANDLORD_ON_PROPERTY
                } else {
                    UserRoleStatus.USER_IS_ALREADY_REGISTERED_AS_LANDLORD
                }
            }

            false -> UserRoleStatus.USER_NOT_REGISTERED_AS_LANDLORD

            null -> throw PrsdbWebException(
                "userIsLandlord has not been set on journey state",
            )
        }

    override fun afterStepIsReached(state: AcceptOrRejectJointLandlordInvitationJourneyState) {
        val userId = actingAsLandlordSessionService.getActingAsUserIdOrCurrentUserId()
        val userIsLandlord = userRolesService.getUserHasLandlordRole(userId)
        state.userIsLandlord = userIsLandlord
        state.propertyOwnershipIdUserIsAlreadyLandlordOn =
            if (userIsLandlord) state.getInvitedPropertyOwnershipIdIfCurrentUserIsLandlordOnIt() else null
    }
}

@JourneyFrameworkComponent
final class CheckUserRoleStep(
    stepConfig: CheckUserRoleStepConfig,
) : JourneyStep.RequestableStep<UserRoleStatus, NoInputFormModel, AcceptOrRejectJointLandlordInvitationJourneyState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "check-user-role"
    }
}

enum class UserRoleStatus {
    USER_IS_ALREADY_REGISTERED_AS_LANDLORD,
    USER_IS_ALREADY_LANDLORD_ON_PROPERTY,
    USER_NOT_REGISTERED_AS_LANDLORD,
}
