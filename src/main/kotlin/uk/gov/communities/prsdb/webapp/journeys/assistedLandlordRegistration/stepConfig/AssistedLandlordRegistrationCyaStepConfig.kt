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
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService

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

    private fun getSummaryList(state: AssistedLandlordRegistrationState) =
        buildList {
            addAll(this@AssistedLandlordRegistrationCyaStepConfig.getIdentityRows(state))
            addAll(this@AssistedLandlordRegistrationCyaStepConfig.getPhoneRow(state))
            addAll(this@AssistedLandlordRegistrationCyaStepConfig.getAddressRows(state))
        }

    private fun getIdentityRows(state: AssistedLandlordRegistrationState): List<SummaryListRowViewModel> =
        listOf(
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.name",
                state.nameStep.formModel.notNullValue(NameFormModel::name),
                Destination.VisitableStep(state.nameStep, state.getCyaJourneyId(state.nameStep)),
            ),
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.dateOfBirth",
                state.dateOfBirthStep.formModel.toLocalDate(),
                Destination.VisitableStep(state.dateOfBirthStep, state.getCyaJourneyId(state.dateOfBirthStep)),
            ),
        )

    private fun getPhoneRow(state: AssistedLandlordRegistrationState): List<SummaryListRowViewModel> =
        listOf(
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.telephoneNumber",
                state.phoneNumberStep.formModel.notNullValue(PhoneNumberFormModel::phoneNumber),
                Destination.VisitableStep(state.phoneNumberStep, state.getCyaJourneyId(state.phoneNumberStep)),
            ),
        )

    private fun getAddressRows(state: AssistedLandlordRegistrationState): List<SummaryListRowViewModel> =
        listOf(
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.homeAddress",
                state.addressTask.getAddress().singleLineAddress,
                Destination.VisitableStep(
                    state.addressTask.addressInUkStep,
                    state.getCyaJourneyId(state.addressTask.addressInUkStep),
                ),
            ),
        )
}

@JourneyFrameworkComponent
final class AssistedLandlordRegistrationCyaStep(
    stepConfig: AssistedLandlordRegistrationCyaStepConfig,
) : AbstractCheckYourAnswersStep<AssistedLandlordRegistrationState>(stepConfig)
