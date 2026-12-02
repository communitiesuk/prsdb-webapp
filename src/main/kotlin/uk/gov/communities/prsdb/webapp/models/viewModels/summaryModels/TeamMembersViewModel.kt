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
        ): TeamMembersViewModel =
            build(
                members,
                invitations,
                createMemberRow = { member, rowNumber, rowHeadingKey ->
                    createRow(member, rowNumber, rowHeadingKey, member.baseUser.id == currentUserId)
                },
                pendingInvitationActions = { invitation ->
                    listOf(
                        SummaryListRowActionsViewModel("forms.links.resend", TeamMembersController.getResendInvitationPath(invitation.id)),
                        SummaryListRowActionsViewModel(
                            "forms.links.cancel",
                            CancelOrganisationalLandlordInvitationController.getCancelInvitationPath(invitation.id),
                        ),
                    )
                },
                expiredInvitationActions = { invitation ->
                    listOf(
                        SummaryListRowActionsViewModel("forms.links.resend", TeamMembersController.getResendInvitationPath(invitation.id)),
                        SummaryListRowActionsViewModel(
                            "forms.links.remove",
                            TeamMembersController.getRemoveExpiredInvitationPath(invitation.id),
                        ),
                    )
                },
            )

        fun forSystemOperator(
            members: List<OrganisationalLandlordUser>,
            invitations: List<OrganisationalLandlordInvitation>,
            landlordId: Long,
            canActAs: (OrganisationalLandlordUser) -> Boolean,
        ): TeamMembersViewModel =
            build(
                members,
                invitations,
                createMemberRow = { member, rowNumber, rowHeadingKey ->
                    SummaryListRowViewModel(
                        fieldHeading = rowHeadingKey,
                        optionalFieldHeadingParam = rowNumber,
                        fieldValue = member.name,
                        actions =
                            if (canActAs(member)) {
                                listOf(
                                    SummaryListRowActionsViewModel(
                                        "forms.links.actAsThisUser",
                                        ActingAsLandlordController.getActAsLandlordPath(landlordId, member.id),
                                        isPostAction = true,
                                    ),
                                )
                            } else {
                                emptyList()
                            },
                    )
                },
                pendingInvitationActions = { emptyList() },
                expiredInvitationActions = { emptyList() },
            )

        private fun build(
            members: List<OrganisationalLandlordUser>,
            invitations: List<OrganisationalLandlordInvitation>,
            createMemberRow: (OrganisationalLandlordUser, Int, String) -> SummaryListRowViewModel,
            pendingInvitationActions: (OrganisationalLandlordInvitation) -> List<SummaryListRowActionsViewModel>,
            expiredInvitationActions: (OrganisationalLandlordInvitation) -> List<SummaryListRowActionsViewModel>,
        ): TeamMembersViewModel {
            fun rowsForRole(
                role: OrganisationalLandlordUserRole,
                rowHeadingKey: String,
            ) = members
                .filter { it.role == role }
                .sortedBy { it.name.lowercase() }
                .mapIndexed { index, member -> createMemberRow(member, index + 1, rowHeadingKey) }

            fun invitationRows(
                status: OrganisationalLandlordInvitationStatus,
                rowHeadingKey: String,
                actions: (OrganisationalLandlordInvitation) -> List<SummaryListRowActionsViewModel>,
            ) = invitations
                .filter { it.status == status }
                .sortedBy { it.createdDate }
                .mapIndexed { index, invitation ->
                    SummaryListRowViewModel(
                        fieldHeading = rowHeadingKey,
                        optionalFieldHeadingParam = index + 1,
                        fieldValue = invitation.invitedEmail,
                        actions = actions(invitation),
                    )
                }

            return TeamMembersViewModel(
                adminRows = rowsForRole(OrganisationalLandlordUserRole.ADMIN, "teamMembers.administrators.rowHeading"),
                editorRows = rowsForRole(OrganisationalLandlordUserRole.EDITOR, "teamMembers.editors.rowHeading"),
                pendingInvitationRows =
                    invitationRows(
                        OrganisationalLandlordInvitationStatus.PENDING,
                        "teamMembers.invitations.rowHeading",
                        pendingInvitationActions,
                    ),
                expiredInvitationRows =
                    invitationRows(
                        OrganisationalLandlordInvitationStatus.EXPIRED,
                        "teamMembers.invitations.expired.rowHeading",
                        expiredInvitationActions,
                    ),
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
    }
}
