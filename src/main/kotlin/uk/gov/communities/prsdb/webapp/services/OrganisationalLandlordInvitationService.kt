package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpSession
import jakarta.transaction.Transactional
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.ACCEPTED_ORGANISATIONAL_LANDLORD_INVITATION
import uk.gov.communities.prsdb.webapp.constants.ORGANISATIONAL_LANDLORD_INVITATION_TOKEN_WITH_JOURNEY_IDS
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordInvitationStatus
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordInvitation
import uk.gov.communities.prsdb.webapp.database.repository.OrganisationalLandlordInvitationRepository
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper.Companion.sendNotificationAndLogFailures
import uk.gov.communities.prsdb.webapp.helpers.TransactionHelper.Companion.runAfterTransactionCommits
import uk.gov.communities.prsdb.webapp.helpers.extensions.StringExtensions.Companion.containsEmail
import uk.gov.communities.prsdb.webapp.helpers.extensions.StringExtensions.Companion.isSameEmailAs
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.OrganisationalLandlordInvitationAcceptedEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.OrganisationalLandlordInvitationEmail
import java.util.UUID

@PrsdbWebService
class OrganisationalLandlordInvitationService(
    private val invitationRepository: OrganisationalLandlordInvitationRepository,
    private val session: HttpSession,
    private val organisationalLandlordUserService: OrganisationalLandlordUserService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val invitationEmailSender: EmailNotificationService<OrganisationalLandlordInvitationEmail>,
    private val acceptedEmailSender: EmailNotificationService<OrganisationalLandlordInvitationAcceptedEmail>,
    private val prsdbUserService: PrsdbUserService,
    private val userToOrgLandlordUserService: UserToOrgLandlordUserService,
) {
    fun addJourneyIdInvitationTokenPairToSession(
        journeyId: String,
        token: String,
    ) {
        val existingPairs = getJourneyIdInvitationTokenPairsFromSession() ?: mutableListOf()
        existingPairs.add(journeyId to token)
        session.setAttribute(ORGANISATIONAL_LANDLORD_INVITATION_TOKEN_WITH_JOURNEY_IDS, existingPairs)
    }

    fun clearJourneyIdInvitationTokenPairsForTokenFromSession(token: String) {
        val remainingPairs = getJourneyIdInvitationTokenPairsFromSession()?.filter { pair -> pair.second != token }
        session.setAttribute(ORGANISATIONAL_LANDLORD_INVITATION_TOKEN_WITH_JOURNEY_IDS, remainingPairs)
    }

    fun storeInvitationAcceptedInSession() {
        session.setAttribute(ACCEPTED_ORGANISATIONAL_LANDLORD_INVITATION, true)
    }

    fun isAcceptedInvitationInSession(): Boolean = session.getAttribute(ACCEPTED_ORGANISATIONAL_LANDLORD_INVITATION) == true

    @Transactional
    fun acceptInvitation(
        journeyId: String,
        baseUserId: String,
        name: String,
        email: String,
    ): String {
        val invitation =
            getPendingInvitationForJourneyIdOrNull(journeyId)
                ?: throw PrsdbWebException(
                    "Could not find a pending organisational landlord invitation associated with journey $journeyId",
                )

        val baseUser = prsdbUserService.findOrCreatePrsdbUser(baseUserId)
        organisationalLandlordUserService.createOrganisationalLandlordUser(
            organisationalLandlord = invitation.organisationalLandlord,
            baseUser = baseUser,
            name = name,
            email = email,
            role = invitation.role,
        )
        invitationRepository.delete(invitation)

        val isAdmin = invitation.role == OrganisationalLandlordUserRole.ADMIN
        val confirmationEmail =
            OrganisationalLandlordInvitationAcceptedEmail(
                recipientName = name,
                roleName = if (isAdmin) "administrator" else "editor",
                organisationName = invitation.organisationalLandlord.name,
                isAdmin = isAdmin,
                dashboardUrl = absoluteUrlProvider.buildLandlordDashboardUri(),
            )
        runAfterTransactionCommits {
            sendNotificationAndLogFailures("the organisational landlord invitation acceptance confirmation email") {
                acceptedEmailSender.sendEmail(email, confirmationEmail)
            }
        }

        return invitation.token.toString()
    }

    fun getInvitationForJourneyIdOrNull(journeyId: String): OrganisationalLandlordInvitation? {
        val token =
            getJourneyIdInvitationTokenPairsFromSession()
                ?.find { it.first == journeyId }
                ?.second
                ?: return null

        val tokenUuid =
            try {
                UUID.fromString(token)
            } catch (_: IllegalArgumentException) {
                return null
            }

        return invitationRepository.findByToken(tokenUuid)
    }

    fun getPendingInvitationForJourneyIdOrNull(journeyId: String): OrganisationalLandlordInvitation? =
        getInvitationForJourneyIdOrNull(journeyId)
            ?.takeIf { it.status == OrganisationalLandlordInvitationStatus.PENDING }

    @Transactional
    fun createInvitation(
        invitedEmail: String,
        role: OrganisationalLandlordUserRole,
        organisationalLandlord: OrganisationalLandlord,
    ) {
        // Re-check against the database when saving, as another admin may have invited the same email since validation ran
        if (getPendingInvitedAndMemberEmails(organisationalLandlord).containsEmail(invitedEmail)) return

        hideExpiredInvitationsForEmail(organisationalLandlord, invitedEmail)

        val invitation =
            OrganisationalLandlordInvitation(
                token = UUID.randomUUID(),
                invitedEmail = invitedEmail,
                organisationalLandlord = organisationalLandlord,
                role = role,
            )
        invitationRepository.save(invitation)

        sendInvitationEmail(invitedEmail, organisationalLandlord, invitation.token)
    }

    @Transactional
    fun resendInvitation(
        invitationId: Long,
        organisationalLandlord: OrganisationalLandlord,
    ): String {
        val invitation = getInvitationForOrganisation(invitationId, organisationalLandlord)

        val token = invitation.token
        val invitedEmail = invitation.invitedEmail
        val role = invitation.role

        // Flush the delete before saving the replacement, as the token must be unique
        invitationRepository.delete(invitation)
        invitationRepository.flush()
        invitationRepository.save(OrganisationalLandlordInvitation(token, invitedEmail, organisationalLandlord, role))

        sendInvitationEmail(invitedEmail, organisationalLandlord, token)
        return invitedEmail
    }

    // Expired and hidden invitations can no longer be accepted, so they must not block re-inviting that email address
    fun getPendingInvitedAndMemberEmails(organisationalLandlord: OrganisationalLandlord): List<String> =
        invitationRepository
            .findByOrganisationalLandlord(organisationalLandlord)
            .filter { it.status == OrganisationalLandlordInvitationStatus.PENDING }
            .map { it.invitedEmail } +
            organisationalLandlordUserService.getOrganisationalLandlordUsers(organisationalLandlord).map { it.email }

    fun getInvitationsForOrganisation(organisationalLandlord: OrganisationalLandlord): List<OrganisationalLandlordInvitation> =
        invitationRepository.findByOrganisationalLandlord(organisationalLandlord)

    @Transactional
    fun hideExpiredInvitation(
        invitationId: Long,
        organisationalLandlord: OrganisationalLandlord,
    ) {
        val invitation = getInvitationForOrganisation(invitationId, organisationalLandlord)

        if (invitation.status != OrganisationalLandlordInvitationStatus.EXPIRED) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Only expired invitations can be hidden")
        }

        invitation.markAsHidden()
        invitationRepository.save(invitation)
    }

    fun getPendingInvitationIfAuthorized(invitationId: Long): OrganisationalLandlordInvitation {
        val currentAdmin =
            userToOrgLandlordUserService
                .getOrganisationalLandlordUserForCurrentUser()
                ?.takeIf { it.role == OrganisationalLandlordUserRole.ADMIN }
                ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Current user is not an organisation admin")

        val invitation = getInvitationForOrganisation(invitationId, currentAdmin.organisationalLandlord)

        if (invitation.status != OrganisationalLandlordInvitationStatus.PENDING) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation with id $invitationId is not pending")
        }

        return invitation
    }

    @Transactional
    fun cancelInvitationIfAuthorized(invitationId: Long) {
        invitationRepository.delete(getPendingInvitationIfAuthorized(invitationId))
    }

    private fun getInvitationById(invitationId: Long): OrganisationalLandlordInvitation =
        invitationRepository.findById(invitationId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation with id $invitationId was not found")
        }

    private fun getInvitationForOrganisation(
        invitationId: Long,
        organisationalLandlord: OrganisationalLandlord,
    ): OrganisationalLandlordInvitation {
        val invitation = getInvitationById(invitationId)

        // Invitations belonging to another organisation are reported as not found, so that their existence is not disclosed
        if (invitation.organisationalLandlord.id != organisationalLandlord.id) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation with id $invitationId was not found")
        }

        return invitation
    }

    private fun hideExpiredInvitationsForEmail(
        organisationalLandlord: OrganisationalLandlord,
        email: String,
    ) {
        invitationRepository
            .findByOrganisationalLandlord(organisationalLandlord)
            .filter { it.status == OrganisationalLandlordInvitationStatus.EXPIRED && it.invitedEmail.isSameEmailAs(email) }
            .forEach { expiredInvitation ->
                expiredInvitation.markAsHidden()
                invitationRepository.save(expiredInvitation)
            }
    }

    private fun sendInvitationEmail(
        invitedEmail: String,
        organisationalLandlord: OrganisationalLandlord,
        token: UUID,
    ) {
        invitationEmailSender.sendEmail(
            invitedEmail,
            OrganisationalLandlordInvitationEmail(
                inviterName = getCurrentOrganisationalLandlordUserName(),
                organisationName = organisationalLandlord.name,
                invitationUri = absoluteUrlProvider.buildOrganisationalLandlordInvitationUri(token.toString()),
            ),
        )
    }

    private fun getCurrentOrganisationalLandlordUserName(): String =
        userToOrgLandlordUserService.getOrganisationalLandlordUserForCurrentUser()?.name
            ?: throw PrsdbWebException(
                "Current user ${SecurityContextHolder.getContext().authentication!!.name} is not an organisational landlord user",
            )

    @Suppress("UNCHECKED_CAST")
    private fun getJourneyIdInvitationTokenPairsFromSession(): MutableList<Pair<String, String>>? =
        session
            .getAttribute(ORGANISATIONAL_LANDLORD_INVITATION_TOKEN_WITH_JOURNEY_IDS) as? MutableList<Pair<String, String>>
}
