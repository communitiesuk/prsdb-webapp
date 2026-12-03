package uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.states

import uk.gov.communities.prsdb.webapp.journeys.assistedLandlordRegistration.stepConfig.AssistedLandlordRegistrationCyaStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.DateOfBirthStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PhoneNumberStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.FinishCyaJourneyStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.CheckYourAnswersJourneyState
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.NameStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.LandlordAddressTask

interface AssistedLandlordRegistrationState : CheckYourAnswersJourneyState {
    val privacyNoticeStep: PrivacyNoticeStep
    val nameStep: NameStep
    val dateOfBirthStep: DateOfBirthStep
    val phoneNumberStep: PhoneNumberStep
    val addressTask: LandlordAddressTask
    override val finishCyaStep: FinishCyaJourneyStep
    override val cyaStep: AssistedLandlordRegistrationCyaStep
}
