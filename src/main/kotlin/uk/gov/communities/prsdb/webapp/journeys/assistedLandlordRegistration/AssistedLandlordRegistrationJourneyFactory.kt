package uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration

import org.springframework.beans.factory.ObjectFactory
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.controllers.RegisterAssistedLandlordController.Companion.ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.journeys.AbstractJourneyState
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyState
import uk.gov.communities.prsdb.webapp.journeys.JourneyStateService
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.tasks.AssistedLandlordRegistrationTask
import uk.gov.communities.prsdb.webapp.journeys.builders.JourneyBuilder.Companion.journey
import uk.gov.communities.prsdb.webapp.journeys.isComplete
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.DeleteJourneyStep
import java.security.Principal

@JourneyFrameworkComponent("assistedLandlordRegistrationJourneyFactory")
class AssistedLandlordRegistrationJourneyFactory(
    private val stateFactory: ObjectFactory<AssistedLandlordRegistrationJourneyState>,
) {
    fun createJourneySteps(): Map<String, StepLifecycleOrchestrator> {
        val state = stateFactory.getObject()

        val checkingAnswersFor = state.assistedLandlordRegistrationTask.checkingAnswersFor
        return if (checkingAnswersFor == null) {
            mainJourneyMap(state)
        } else {
            AssistedLandlordRegistrationTask.checkYourAnswersJourneyMap(state.assistedLandlordRegistrationTask, checkingAnswersFor)
        }
    }

    private fun mainJourneyMap(state: AssistedLandlordRegistrationJourneyState): Map<String, StepLifecycleOrchestrator> =
        journey(state) {
            configureFirst {
                backDestination { Destination.ExternalUrl(SYSTEM_OPERATOR_DASHBOARD_URL) }
            }
            unreachableStepStep { journey.assistedLandlordRegistrationTask.privacyNoticeStep }
            section {
                withHeadingMessageKey("registerAsALandlord.caption", shouldUseNumbering = false)
                task(journey.assistedLandlordRegistrationTask) {
                    initialStep()
                    nextStep { journey.deleteJourneyStep }
                }
            }
            step(journey.deleteJourneyStep) {
                parents { journey.assistedLandlordRegistrationTask.isComplete() }
                nextUrl { ASSISTED_LANDLORD_REGISTRATION_CONFIRMATION_ROUTE }
            }
        }

    fun initializeJourneyState(user: Principal): String {
        val state = stateFactory.getObject()
        return state.initializeState(user)
    }
}

@JourneyFrameworkComponent("assistedLandlordRegistrationJourney")
class AssistedLandlordRegistrationJourney(
    override val assistedLandlordRegistrationTask: AssistedLandlordRegistrationTask,
    override val deleteJourneyStep: DeleteJourneyStep,
    journeyStateService: JourneyStateService,
) : AbstractJourneyState(journeyStateService),
    AssistedLandlordRegistrationJourneyState {
    override fun generateJourneyId(seed: Any?): String {
        val user = seed as? Principal
        return super<AbstractJourneyState>.generateJourneyId(user?.let { generateSeedForUser(user) })
    }

    companion object {
        private fun generateSeedForUser(user: Principal): String =
            "Assisted landlord registration journey for ${user.name} at time ${System.currentTimeMillis()}"
    }
}

interface AssistedLandlordRegistrationJourneyState : JourneyState {
    val assistedLandlordRegistrationTask: AssistedLandlordRegistrationTask
    val deleteJourneyStep: DeleteJourneyStep
}
