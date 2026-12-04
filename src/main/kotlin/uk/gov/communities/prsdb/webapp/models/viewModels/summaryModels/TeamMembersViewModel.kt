package uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels

import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordInvitationStatus
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.controllers.ActingAsLandlordController
import uk.gov.communities.prsdb.webapp.controllers.CancelOrganisationalLandlordInvitationController
import uk.gov.communities.prsdb.webapp.controllers.ChangeOrgTeamMemberAccessLevelController
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordInvitation
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordUser

data class TeamMembersViewModel(
    val adminRows: List<SummaryListRowViewModel>,
    val editorRows: List<SummaryListRowViewModel>,
    val pendingInvitationRows: List<SummaryListRowViewModel>,
    val expiredInvitationRows: List<SummaryListRowViewModel>,
) {
    companion object {
        fun fromMembersAndInvitations(
            members: List<OrganisationalLandlordUser>,
            invitations: List<OrganisationalLandlordInvitation>,
            currentUserId: String,
        ) = build(members, invitations, showInvitationActions = true) { member, rowNumber, rowHeadingKey ->
            createRow(member, rowNumber, rowHeadingKey, member.baseUser.id == currentUserId)
        }

        fun forSystemOperator(
            members: List<OrganisationalLandlordUser>,
            invitations: List<OrganisationalLandlordInvitation>,
            landlordId: Long,
            canActAs: (OrganisationalLandlordUser) -> Boolean,
        ) = build(members, invitations, showInvitationActions = false) { member, rowNumber, rowHeadingKey ->
            createSystemOperatorRow(member, rowNumber, rowHeadingKey, landlordId, canActAs(member))
        }

        private fun build(
            members: List<OrganisationalLandlordUser>,
            invitations: List<OrganisationalLandlordInvitation>,
            showInvitationActions: Boolean,
            createMemberRow: (member: OrganisationalLandlordUser, rowNumber: Int, rowHeadingKey: String) -> SummaryListRowViewModel,
        ): TeamMembersViewModel {
            fun rowsForRole(
                role: OrganisationalLandlordUserRole,
                rowHeadingKey: String,
            ) = members
                .filter { it.role == role }
                .sortedBy { it.name.lowercase() }
                .mapIndexed { index, member -> createMemberRow(member, index + 1, rowHeadingKey) }

            fun invitationsWithStatus(status: OrganisationalLandlordInvitationStatus) =
                invitations
                    .filter { it.status == status }
                    .sortedBy { it.createdDate }

            return TeamMembersViewModel(
                adminRows = rowsForRole(OrganisationalLandlordUserRole.ADMIN, "teamMembers.administrators.rowHeading"),
                editorRows = rowsForRole(OrganisationalLandlordUserRole.EDITOR, "teamMembers.editors.rowHeading"),
                pendingInvitationRows =
                    invitationsWithStatus(OrganisationalLandlordInvitationStatus.PENDING)
                        .mapIndexed { index, invitation -> createPendingInvitationRow(invitation, index + 1, showInvitationActions) },
                expiredInvitationRows =
                    invitationsWithStatus(OrganisationalLandlordInvitationStatus.EXPIRED)
                        .mapIndexed { index, invitation -> createExpiredInvitationRow(invitation, index + 1, showInvitationActions) },
            )
        }

        private fun createRow(
            member: OrganisationalLandlordUser,
            rowNumber: Int,
            rowHeadingKey: String,
            isCurrentUser: Boolean,
        ) = SummaryListRowViewModel(
            fieldHeading = rowHeadingKey,
            optionalFieldHeadingParam = rowNumber,
            fieldValue = if (isCurrentUser) "teamMembers.currentUserName" else member.name,
            optionalFieldValueParam = if (isCurrentUser) member.name else null,
            actions =
                if (isCurrentUser) {
                    emptyList()
                } else {
                    listOf(
                        SummaryListRowActionsViewModel(
                            "forms.links.change",
                            ChangeOrgTeamMemberAccessLevelController.getChangeAccessLevelPath(member.id),
                        ),
                    )
                },
        )

        private fun createSystemOperatorRow(
            member: OrganisationalLandlordUser,
            rowNumber: Int,
            rowHeadingKey: String,
            landlordId: Long,
            canActAs: Boolean,
        ) = SummaryListRowViewModel(
            fieldHeading = rowHeadingKey,
            optionalFieldHeadingParam = rowNumber,
            fieldValue = member.name,
            actions =
                if (canActAs) {
                    listOf(
                        SummaryListRowActionsViewModel(
                            "teamMembers.systemOperatorView.actAsThisUser",
                            ActingAsLandlordController.getActAsLandlordPath(landlordId, member.id),
                            isPostAction = true,
                        ),
                    )
                } else {
                    emptyList()
                },
        )

        private fun createPendingInvitationRow(
            invitation: OrganisationalLandlordInvitation,
            rowNumber: Int,
            showActions: Boolean,
        ) = SummaryListRowViewModel(
            fieldHeading = "teamMembers.invitations.rowHeading",
            optionalFieldHeadingParam = rowNumber,
            fieldValue = invitation.invitedEmail,
            actions =
                if (showActions) {
                    listOf(
                        SummaryListRowActionsViewModel("forms.links.resend", TeamMembersController.getResendInvitationPath(invitation.id)),
                        SummaryListRowActionsViewModel(
                            "forms.links.cancel",
                            CancelOrganisationalLandlordInvitationController.getCancelInvitationPath(invitation.id),
                        ),
                    )
                } else {
                    emptyList()
                },
        )

        private fun createExpiredInvitationRow(
            invitation: OrganisationalLandlordInvitation,
            rowNumber: Int,
            showActions: Boolean,
        ) = SummaryListRowViewModel(
            fieldHeading = "teamMembers.invitations.expired.rowHeading",
            optionalFieldHeadingParam = rowNumber,
            fieldValue = invitation.invitedEmail,
            actions =
                if (showActions) {
                    listOf(
                        SummaryListRowActionsViewModel("forms.links.resend", TeamMembersController.getResendInvitationPath(invitation.id)),
                        SummaryListRowActionsViewModel(
                            "forms.links.remove",
                            TeamMembersController.getRemoveExpiredInvitationPath(invitation.id),
                        ),
                    )
                } else {
                    emptyList()
                },
        )
    }
}
