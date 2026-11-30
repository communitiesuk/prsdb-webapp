package uk.gov.communities.prsdb.webapp.journeys.landlordDeregistration.stepConfig

import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.AbstractInternalStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.landlordDeregistration.LandlordDeregistrationJourneyState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LandlordNoPropertiesDeregistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LandlordWithPropertiesDeregistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyDetailsEmailSectionList
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.services.CurrentUserService
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.LandlordDeregistrationService
import uk.gov.communities.prsdb.webapp.services.SecurityContextService
import uk.gov.communities.prsdb.webapp.services.SwapToIndividualNudgeEmailService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService

@JourneyFrameworkComponent
class DeregisterStepConfig(
    private val landlordDeregistrationService: LandlordDeregistrationService,
    private val userToLandlordService: UserToLandlordService,
    private val securityContextService: SecurityContextService,
    private val currentUserService: CurrentUserService,
    private val confirmationWithPropertiesEmailSender: EmailNotificationService<LandlordWithPropertiesDeregistrationConfirmationEmail>,
    private val confirmationWithNoPropertiesEmailSender: EmailNotificationService<LandlordNoPropertiesDeregistrationConfirmationEmail>,
    private val swapToIndividualNudgeEmailService: SwapToIndividualNudgeEmailService,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) : AbstractInternalStepConfig<Complete, LandlordDeregistrationJourneyState>() {
    override fun mode(state: LandlordDeregistrationJourneyState): Complete = Complete.COMPLETE

    override fun afterStepIsReached(state: LandlordDeregistrationJourneyState) {
        val baseUserId = SecurityContextHolder.getContext().authentication!!.name
        val landlord = userToLandlordService.getCurrentLandlordForUser()

        val soleLandlordProperties = landlord.landlordships.toList()
        val landlordHadActiveSoloProperties = soleLandlordProperties.isNotEmpty()
        val jointlyOwnedProperties = landlord.landlordships.filterNot { it.isSolelyOwnedBy(landlord) }

        val currentUser = currentUserService.getRegisteredUserDetails()

        landlordDeregistrationService.deregisterIndividualLandlord(baseUserId)
        landlordDeregistrationService.addLandlordHadActivePropertiesToSession(landlordHadActiveSoloProperties)

        if (landlordHadActiveSoloProperties) {
            val propertySectionList = PropertyDetailsEmailSectionList.fromPropertyOwnerships(soleLandlordProperties)
            confirmationWithPropertiesEmailSender.sendEmail(
                currentUser.email,
                LandlordWithPropertiesDeregistrationConfirmationEmail(currentUser.name, propertySectionList),
            )
        } else {
            confirmationWithNoPropertiesEmailSender.sendEmail(
                currentUser.email,
                LandlordNoPropertiesDeregistrationConfirmationEmail(currentUser.name),
            )
        }
        // TODO: PDJB-1274: Update emails to account for other users in the org

        jointlyOwnedProperties.forEach {
            swapToIndividualNudgeEmailService.sendNudgeEmailIfApplicable(it)
        }

        // While acting, the session's security context belongs to the system operator, and the acting token already
        // reloads the landlord's roles on every request
        if (!actingAsLandlordSessionService.isActingAsLandlord()) {
            securityContextService.refreshContext()
        }
    }

    override fun resolveNextDestination(
        state: LandlordDeregistrationJourneyState,
        defaultDestination: Destination,
    ): Destination {
        state.deleteJourney()
        return defaultDestination
    }
}

@JourneyFrameworkComponent
class DeregisterStep(
    stepConfig: DeregisterStepConfig,
) : JourneyStep.InternalStep<Complete, LandlordDeregistrationJourneyState>(stepConfig)
