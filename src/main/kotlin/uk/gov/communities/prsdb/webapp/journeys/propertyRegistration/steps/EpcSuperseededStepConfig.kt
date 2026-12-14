package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.EpcDetailState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NoInputFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.TicketPanelLinkViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.EpcCertificateUrlProvider

@JourneyFrameworkComponent
class EpcSuperseededStepConfig(
    private val epcCertificateUrlProvider: EpcCertificateUrlProvider,
    private val featureFlagManager: FeatureFlagManager,
) : AbstractRequestableStepConfig<Complete, NoInputFormModel, EpcDetailState>() {
    override val formModelClass = NoInputFormModel::class

    override fun getStepSpecificContent(state: EpcDetailState): Map<String, Any?> {
        val supersededEpc = state.epcRetrievedByCertificateNumber
        val latestEpc = state.updatedEpcRetrievedByCertificateNumber
        val messageKeyPrefix = "propertyCompliance.epcTask.epcSuperseded"
        // TODO PDJB-2006: Always split the addresses into lines when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        val showMultiLineAddress = featureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)

        return mapOf(
            "supersededEpcSummaryListRows" to
                listOf(
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.supersededEpc.address",
                        fieldValue = supersededEpc?.let { if (showMultiLineAddress) it.addressLines else it.singleLineAddress },
                    ),
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.supersededEpc.energyRating",
                        fieldValue = supersededEpc?.energyRatingUppercase,
                    ),
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.supersededEpc.expiryDate",
                        fieldValue = supersededEpc?.expiryDateAsJavaLocalDate,
                    ),
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.supersededEpc.certificateNumber",
                        fieldValue = supersededEpc?.certificateNumber,
                    ),
                ),
            "latestEpcSummaryListRows" to
                listOf(
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.latestEpc.address",
                        fieldValue = latestEpc?.let { if (showMultiLineAddress) it.addressLines else it.singleLineAddress },
                    ),
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.latestEpc.energyRating",
                        fieldValue = latestEpc?.energyRatingUppercase,
                    ),
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.latestEpc.expiryDate",
                        fieldValue = latestEpc?.expiryDateAsJavaLocalDate,
                    ),
                    SummaryListRowViewModel(
                        fieldHeading = "$messageKeyPrefix.latestEpc.certificateNumber",
                        fieldValue = latestEpc?.certificateNumber,
                    ),
                ),
            "ticketPanelHeading" to "$messageKeyPrefix.latestEpc.heading",
            "ticketPanelLink" to
                latestEpc?.let {
                    TicketPanelLinkViewModel(
                        text = "$messageKeyPrefix.latestEpc.viewFullEpc",
                        url = epcCertificateUrlProvider.getEpcCertificateUrl(it.certificateNumber),
                        opensInNewTab = true,
                    )
                },
            "searchAgainUrl" to Destination(state.findYourEpcStep).toUrlStringOrNull(),
        )
    }

    override fun chooseTemplate(state: EpcDetailState) = "forms/confirmUpdatedEpcForm"

    override fun mode(state: EpcDetailState) = getFormModelFromStateOrNull(state)?.let { Complete.COMPLETE }

    override fun afterStepDataIsAdded(state: EpcDetailState) {
        state.acceptedEpc = state.updatedEpcRetrievedByCertificateNumber
    }
}

@JourneyFrameworkComponent
final class EpcSuperseededStep(
    stepConfig: EpcSuperseededStepConfig,
) : RequestableStep<Complete, NoInputFormModel, EpcDetailState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "epc-superseded"
    }
}
