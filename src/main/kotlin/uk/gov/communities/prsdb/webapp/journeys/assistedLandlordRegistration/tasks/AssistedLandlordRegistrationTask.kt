package uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.tasks

import kotlinx.datetime.Instant
import org.springframework.beans.factory.ObjectFactory
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStateService
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.TaskWithoutDependencies
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.states.AssistedLandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.stepConfig.AssistedLandlordRegistrationCyaStep
import uk.gov.communities.prsdb.webapp.journeys.builders.JourneyBuilder.Companion.journey
import uk.gov.communities.prsdb.webapp.journeys.isComplete
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.DateOfBirthStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PhoneNumberStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.FinishCyaJourneyStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.CheckYourAnswersJourneyState.Companion.checkAnswerStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.CheckYourAnswersJourneyState.Companion.checkAnswerTask
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AddressInUkStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.NameStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.LandlordAddressTask

@JourneyFrameworkComponent
class AssistedLandlordRegistrationTask(
    override val privacyNoticeStep: PrivacyNoticeStep,
    override val nameStep: NameStep,
    override val dateOfBirthStep: DateOfBirthStep,
    override val phoneNumberStep: PhoneNumberStep,
    override val addressTask: LandlordAddressTask,
    override val cyaStep: AssistedLandlordRegistrationCyaStep,
    override val finishCyaStep: FinishCyaJourneyStep,
    journeyStateService: JourneyStateService,
    override val stateFactory: ObjectFactory<AssistedLandlordRegistrationTask>,
) : TaskWithoutDependencies<AssistedLandlordRegistrationState>(journeyStateService),
    AssistedLandlordRegistrationState {
    override var originalJourneyUpdated: Instant? by delegateProvider.nullableDelegate("originalJourneyUpdated")
    override var cyaJourneys: Map<String, String> = mapOf()
    override var checkingAnswersFor: String? by delegateProvider.nullableDelegate("checkingAnswersFor")
    override var cyaUrlPath: String? by delegateProvider.nullableDelegate("cyaRouteSegment")

    override val taskState get() = this

    override fun makeSubJourney(state: AssistedLandlordRegistrationState) =
        subJourney(state) {
            step(journey.privacyNoticeStep) {
                routeSegment(PrivacyNoticeStep.ROUTE_SEGMENT)
                nextStep { journey.nameStep }
            }
            step(journey.nameStep) {
                routeSegment(NameStep.ROUTE_SEGMENT)
                parents { journey.privacyNoticeStep.isComplete() }
                nextStep { journey.dateOfBirthStep }
            }
            step(journey.dateOfBirthStep) {
                routeSegment(DateOfBirthStep.ROUTE_SEGMENT)
                parents { journey.nameStep.isComplete() }
                nextStep { journey.phoneNumberStep }
            }
            step(journey.phoneNumberStep) {
                routeSegment(PhoneNumberStep.ROUTE_SEGMENT)
                parents { journey.dateOfBirthStep.isComplete() }
                nextStep { journey.addressTask.firstStep }
            }
            task(journey.addressTask) {
                parents { journey.phoneNumberStep.isComplete() }
                nextStep { journey.cyaStep }
            }
            step(journey.cyaStep) {
                routeSegment(AbstractCheckYourAnswersStep.ROUTE_SEGMENT)
                parents { journey.addressTask.isComplete() }
                backUrl { journey.addressTask.exitStep.backUrl }
                nextStep { exitStep }
            }
            exitStep {
                parents { journey.cyaStep.isComplete() }
            }
        }

    companion object {
        fun <T : AssistedLandlordRegistrationState> checkYourAnswersJourneyMap(
            state: T,
            checkingAnswersFor: String,
        ): Map<String, StepLifecycleOrchestrator> =
            journey(state) {
                unreachableStepDestination { journey.returnToCyaPageDestination }
                configureFirst { backDestination { journey.returnToCyaPageDestination } }
                when (checkingAnswersFor) {
                    NameStep.ROUTE_SEGMENT -> {
                        checkAnswerStep(journey.nameStep, NameStep.ROUTE_SEGMENT)
                    }

                    DateOfBirthStep.ROUTE_SEGMENT -> {
                        checkAnswerStep(journey.dateOfBirthStep, DateOfBirthStep.ROUTE_SEGMENT)
                    }

                    PhoneNumberStep.ROUTE_SEGMENT -> {
                        checkAnswerStep(journey.phoneNumberStep, PhoneNumberStep.ROUTE_SEGMENT)
                    }

                    AddressInUkStep.ROUTE_SEGMENT -> {
                        checkAnswerTask(journey.addressTask, null)
                    }
                }
                step(journey.finishCyaStep) {
                    initialStep()
                    nextDestination { Destination.Nowhere() }
                }
            }
    }
}
