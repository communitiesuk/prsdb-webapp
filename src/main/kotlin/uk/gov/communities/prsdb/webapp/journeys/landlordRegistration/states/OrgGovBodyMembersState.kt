package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states

import uk.gov.communities.prsdb.webapp.journeys.JourneyState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.HasAnyGovBodyMembersStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgGovBodyMemberDobStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgGovBodyMemberListStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgGovBodyMemberNameStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgGovBodyWhoToProvideStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.RemoveGovBodyMemberStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.SaveGovBodyMemberStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.SetStateForGovBodyMemberEditStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.InternationalAddressTask

interface OrgGovBodyMembersState :
    JourneyState,
    GovBodyMembersListState {
    val orgGovBodyWhoToProvideStep: OrgGovBodyWhoToProvideStep
    val orgGovBodyMemberNameStep: OrgGovBodyMemberNameStep
    val orgGovBodyMemberDobStep: OrgGovBodyMemberDobStep
    val govBodyMemberAddressTask: InternationalAddressTask
    val orgGovBodyMemberListStep: OrgGovBodyMemberListStep
    val hasAnyGovBodyMembersStep: HasAnyGovBodyMembersStep
    val saveGovBodyMemberStep: SaveGovBodyMemberStep
    val setStateForGovBodyMemberEditStep: SetStateForGovBodyMemberEditStep
    val removeGovBodyMemberStep: RemoveGovBodyMemberStep
    val allowRemovingLastMember: Boolean
}

fun OrgGovBodyMembersState.clearGovBodyMemberFormData() {
    orgGovBodyWhoToProvideStep.clearFormData()
    orgGovBodyMemberNameStep.clearFormData()
    orgGovBodyMemberDobStep.clearFormData()
    govBodyMemberAddressTask.clearFormData()
}

class OrgGovBodyMembersDependencies(
    // The state slice that owns the collected members. The reusable members task reads and writes the
    // members list through this, so the list can live in the enclosing outer task or journey.
    val listState: GovBodyMembersListState,
    val allowRemovingLastMember: Boolean = true,
)
