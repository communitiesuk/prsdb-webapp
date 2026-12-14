package uk.gov.communities.prsdb.webapp.journeys.shared.helpers

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.ElectricalSafetyRegistrationCyaSummaryRowsFactory
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.EpcRegistrationCyaSummaryRowsFactory
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.GasSafetyRegistrationCyaSummaryRowsFactory
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.ElectricalSafetyState
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.EpcState
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyState
import uk.gov.communities.prsdb.webapp.journeys.shared.states.CheckYourAnswersJourneyState
import uk.gov.communities.prsdb.webapp.services.EpcCertificateUrlProvider
import uk.gov.communities.prsdb.webapp.services.UploadService

@PrsdbWebService
class ComplianceDetailsHelper(
    private val epcCertificateUrlProvider: EpcCertificateUrlProvider,
    private val uploadService: UploadService,
    private val featureFlagManager: FeatureFlagManager,
) {
    fun getGasSafetyCyaContent(
        cyaState: CheckYourAnswersJourneyState,
        gasSafetyState: GasSafetyState,
    ): Map<String, Any?> {
        val factory =
            GasSafetyRegistrationCyaSummaryRowsFactory(gasSafetyState.gasSafetyDetailsTask, uploadService) { step ->
                Destination.VisitableStep(step, cyaState.getCyaJourneyId(step))
            }
        return mapOf(
            "gasSupplyRows" to factory.createGasSupplyRows(),
            "gasCertRows" to factory.createCertRows(),
            "gasInsetTextKey" to factory.getInsetTextKey(),
        )
    }

    fun getElectricalSafetyCyaContent(
        cyaState: CheckYourAnswersJourneyState,
        electricalSafetyState: ElectricalSafetyState,
    ): Map<String, Any?> {
        val factory =
            ElectricalSafetyRegistrationCyaSummaryRowsFactory(electricalSafetyState.electricalSafetyDetailsTask, uploadService) { step ->
                Destination.VisitableStep(step, cyaState.getCyaJourneyId(step))
            }
        return mapOf(
            "electricalRows" to factory.createRows(),
            "electricalInsetTextKey" to factory.getInsetTextKey(),
        )
    }

    fun getEpcCyaContent(
        cyaState: CheckYourAnswersJourneyState,
        epcState: EpcState,
    ): Map<String, Any?> {
        val factory =
            EpcRegistrationCyaSummaryRowsFactory(
                epcCertificateUrlProvider,
                epcState.epcDetailsTask,
                // TODO PDJB-2006: Remove this argument when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
                featureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE),
            ) { step ->
                Destination.VisitableStep(step, cyaState.getCyaJourneyId(step))
            }
        return mapOf(
            "epcCardTitle" to factory.createEpcCardTitle(),
            "epcCardActions" to factory.createEpcCardActions(),
            "epcCardRows" to factory.createEpcCardRows(),
            "epcExpiredTextKey" to factory.getEpcExpiredTextKey(),
            "tenancyCheckRows" to factory.createTenancyCheckRows(),
            "lowRatingTextKey" to factory.getLowRatingTextKey(),
            "exemptionReasonRows" to factory.createExemptionReasonRows(),
            "nonEpcRows" to factory.createNonEpcRows(),
            "epcInsetTextKey" to factory.getInsetTextKey(),
        )
    }
}
