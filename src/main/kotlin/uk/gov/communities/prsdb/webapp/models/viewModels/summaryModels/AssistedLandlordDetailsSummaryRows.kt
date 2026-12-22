package uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels

import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import java.time.LocalDate

// Shared by the assisted registration CYA page and the registration confirmation letter so they show the same details
fun assistedLandlordDetailsSummaryRows(
    name: String,
    dateOfBirth: LocalDate,
    phoneNumber: String,
    address: AddressDataModel,
    nameChangeDestination: Destination = Destination.Nowhere(),
    dateOfBirthChangeDestination: Destination = Destination.Nowhere(),
    phoneNumberChangeDestination: Destination = Destination.Nowhere(),
    addressChangeDestination: Destination = Destination.Nowhere(),
): List<SummaryListRowViewModel> =
    listOf(
        SummaryListRowViewModel.forCheckYourAnswersPage(
            "registerAsALandlord.checkAnswers.rowHeading.name",
            name,
            nameChangeDestination,
        ),
        SummaryListRowViewModel.forCheckYourAnswersPage(
            "registerAsALandlord.checkAnswers.rowHeading.dateOfBirth",
            dateOfBirth,
            dateOfBirthChangeDestination,
        ),
        SummaryListRowViewModel.forCheckYourAnswersPage(
            "registerAsALandlord.checkAnswers.rowHeading.telephoneNumber",
            phoneNumber,
            phoneNumberChangeDestination,
        ),
        SummaryListRowViewModel.forCheckYourAnswersPage(
            "registerAsALandlord.checkAnswers.rowHeading.homeAddress",
            address.toMultiLineAddress().split("\n"),
            addressChangeDestination,
        ),
    )
