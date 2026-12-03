package uk.gov.communities.prsdb.webapp.journeys.propertyReactivation.steps

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.AbstractInternalStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep
import uk.gov.communities.prsdb.webapp.journeys.propertyReactivation.PropertyReactivationJourneyState
import uk.gov.communities.prsdb.webapp.services.PropertyReactivationService

enum class ReactivationRouteMode {
    FREE,
    PAYMENT_REQUIRED,
}

@JourneyFrameworkComponent
class ReactivationRouteStepConfig(
    private val propertyReactivationService: PropertyReactivationService,
) : AbstractInternalStepConfig<ReactivationRouteMode, PropertyReactivationJourneyState>() {
    override fun afterStepIsReached(state: PropertyReactivationJourneyState) {
        state.isPaymentRequired = propertyReactivationService.isPaymentRequired(state.propertyOwnershipId)
    }

    override fun mode(state: PropertyReactivationJourneyState) =
        when (state.isPaymentRequired) {
            true -> ReactivationRouteMode.PAYMENT_REQUIRED
            false -> ReactivationRouteMode.FREE
            null -> null
        }
}

@JourneyFrameworkComponent
class ReactivationRouteStep(
    stepConfig: ReactivationRouteStepConfig,
) : JourneyStep.InternalStep<ReactivationRouteMode, PropertyReactivationJourneyState>(stepConfig)
