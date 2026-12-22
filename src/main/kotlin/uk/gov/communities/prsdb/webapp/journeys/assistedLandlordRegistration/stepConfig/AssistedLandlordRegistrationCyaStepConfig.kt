package uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.stepConfig

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.constants.DEPRECATED
import uk.gov.communities.prsdb.webapp.exceptions.NotNullFormModelValueIsNullException.Companion.notNullValue
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.states.AssistedLandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStepConfig
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NameFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PhoneNumberFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PrivacyNoticeFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.assistedLandlordDetailsSummaryRows
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService

// This mirrors LandlordRegistrationCyaStepConfig and must be kept in sync with it. It is a separate class
// because the assisted registration journey collects a smaller set of answers (no email/phone verification,
// no organisation support) and registers the landlord via a system operator rather than self-registration.

// If new fields are shown on the CYA page, update assistedLandlordDetailsSummaryRows.
// This will mean that we show these fields in the letters sent to the ADS landlord too.
// Double check this is desired and if so that we have appropriate handlers for them.
@JourneyFrameworkComponent
class AssistedLandlordRegistrationCyaStepConfig(
    private val landlordRegistrationService: LandlordRegistrationService,
) : AbstractCheckYourAnswersStepConfig<AssistedLandlordRegistrationState>() {
    override fun getStepSpecificContent(state: AssistedLandlordRegistrationState): Map<String, Any?> =
        mapOf(
            "title" to "registerAsALandlord.checkAnswers.pageTitle",
            "summaryName" to "registerAsALandlord.checkAnswers.summaryName",
            "showWarning" to true,
            "submitButtonText" to "forms.buttons.confirmAndContinue",
            "insetText" to false,
            "summaryListData" to getSummaryList(state),
        )

    override fun afterStepDataIsAdded(state: AssistedLandlordRegistrationState) {
        landlordRegistrationService.registerAssistedIndividualLandlord(
            name = state.nameStep.formModel.notNullValue(NameFormModel::name),
            dateOfBirth = state.dateOfBirthStep.formModel.toLocalDate(),
            phoneNumber = state.phoneNumberStep.formModel.notNullValue(PhoneNumberFormModel::phoneNumber),
            address = state.addressTask.getAddress(),
            // TODO PDJB-2309: remove once the individual_country_of_residence column is dropped
            countryOfResidence = DEPRECATED,
            hasAcceptedPrivacyNotice = state.privacyNoticeStep.formModel.notNullValue(PrivacyNoticeFormModel::agreesToPrivacyNotice),
        )
    }

    // Overrides AbstractCheckYourAnswersStepConfig, which deletes the journey here.
    // The journey must still exist when the following DeleteJourneyStep checks that the task is complete,
    // so the deletion is deferred until that step instead.
    override fun resolveNextDestination(
        state: AssistedLandlordRegistrationState,
        defaultDestination: Destination,
    ): Destination = defaultDestination

    private fun getSummaryList(state: AssistedLandlordRegistrationState) =
        assistedLandlordDetailsSummaryRows(
            name = state.nameStep.formModel.notNullValue(NameFormModel::name),
            dateOfBirth = state.dateOfBirthStep.formModel.toLocalDate(),
            phoneNumber = state.phoneNumberStep.formModel.notNullValue(PhoneNumberFormModel::phoneNumber),
            address = state.addressTask.getAddress(),
            nameChangeDestination = Destination.VisitableStep(state.nameStep, state.getCyaJourneyId(state.nameStep)),
            dateOfBirthChangeDestination =
                Destination.VisitableStep(state.dateOfBirthStep, state.getCyaJourneyId(state.dateOfBirthStep)),
            phoneNumberChangeDestination =
                Destination.VisitableStep(state.phoneNumberStep, state.getCyaJourneyId(state.phoneNumberStep)),
            addressChangeDestination =
                Destination.VisitableStep(
                    state.addressTask.addressInUkStep,
                    state.getCyaJourneyId(state.addressTask.addressInUkStep),
                ),
        )
}

@JourneyFrameworkComponent
final class AssistedLandlordRegistrationCyaStep(
    stepConfig: AssistedLandlordRegistrationCyaStepConfig,
) : AbstractCheckYourAnswersStep<AssistedLandlordRegistrationState>(stepConfig)
