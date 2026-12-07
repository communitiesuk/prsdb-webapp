package uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels

import uk.gov.communities.prsdb.webapp.controllers.UpdateGoverningBodyController
import uk.gov.communities.prsdb.webapp.controllers.UpdateLeadTrusteeController
import uk.gov.communities.prsdb.webapp.controllers.UpdateOrganisationMainContactController
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationGoverningBodyMember
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.helpers.extensions.addRow
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.LeadTrusteeNameStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgMainContactStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.update.governingBody.InitialiseGovBodyMembersForGovBodyUpdateStep

class OrganisationalLandlordContactsViewModel(
    orgLandlord: OrganisationalLandlord,
    governingBodyMembers: List<OrganisationGoverningBodyMember>,
    withChangeLinks: Boolean = true,
) {
    val mainContactCard: SummaryCardViewModel =
        SummaryCardViewModel(
            title = orgLandlord.mainContactName,
            actions =
                SummaryCardActionViewModel.changeAction(
                    if (withChangeLinks) {
                        "${UpdateOrganisationMainContactController.UPDATE_ORG_MAIN_CONTACT_ROUTE}/${OrgMainContactStep.ROUTE_SEGMENT}"
                    } else {
                        null
                    },
                ),
            summaryList =
                mutableListOf<SummaryListRowViewModel>()
                    .apply {
                        addRow("landlordDetails.org.mainContactEmail", orgLandlord.mainContactEmail)
                        addRow("landlordDetails.org.mainContactPhone", orgLandlord.mainContactPhone)
                    }.toList(),
        )

    val leadTrusteeCard: SummaryCardViewModel? =
        if (!orgLandlord.hasLeadTrustee) {
            null
        } else {
            SummaryCardViewModel(
                title = orgLandlord.leadTrusteeName.orEmpty(),
                actions =
                    SummaryCardActionViewModel.changeAction(
                        if (withChangeLinks) {
                            "${UpdateLeadTrusteeController.UPDATE_LEAD_TRUSTEE_ROUTE}/${LeadTrusteeNameStep.ROUTE_SEGMENT}"
                        } else {
                            null
                        },
                    ),
                summaryList =
                    mutableListOf<SummaryListRowViewModel>()
                        .apply {
                            addRow("landlordDetails.org.leadTrusteeDateOfBirth", orgLandlord.leadTrusteeDateOfBirth)
                            addRow("landlordDetails.org.leadTrusteeEmail", orgLandlord.leadTrusteeEmail)
                            addRow("landlordDetails.org.leadTrusteePhone", orgLandlord.leadTrusteePhone)
                            addRow(
                                "landlordDetails.org.leadTrusteeAddress",
                                orgLandlord.leadTrusteeAddress?.toMultiLineAddress()?.split("\n"),
                            )
                        }.toList(),
            )
        }

    val showGoverningBody: Boolean = orgLandlord.hasGoverningBody

    val governingBodyMembersLinkUrl: String =
        "${UpdateGoverningBodyController.UPDATE_GOVERNING_BODY_ROUTE}/${InitialiseGovBodyMembersForGovBodyUpdateStep.ROUTE_SEGMENT}"

    val showGoverningBodyMembersLink: Boolean = orgLandlord.hasGoverningBody && withChangeLinks

    val governingBodyMemberCards: List<SummaryCardViewModel> =
        governingBodyMembers.map { member ->
            SummaryCardViewModel(
                title = member.name,
                summaryList =
                    mutableListOf<SummaryListRowViewModel>()
                        .apply {
                            addRow("landlordDetails.org.governingBody.role", member.type)
                            addRow("landlordDetails.org.governingBody.memberDateOfBirth", member.dateOfBirth)
                            addRow(
                                "landlordDetails.org.governingBody.memberAddress",
                                member.address.toMultiLineAddress().split("\n"),
                            )
                        }.toList(),
            )
        }

    val registrationContactCard: SummaryCardViewModel =
        SummaryCardViewModel(
            title = orgLandlord.registrantName,
            summaryList =
                mutableListOf<SummaryListRowViewModel>()
                    .apply {
                        addRow("landlordDetails.org.registrationContactDateOfBirth", orgLandlord.registrantDateOfBirth)
                        addRow("landlordDetails.org.registrationContactEmail", orgLandlord.registrantEmail)
                        addRow("landlordDetails.org.registrationContactPhone", orgLandlord.registrantPhoneNumber)
                    }.toList(),
        )
}
