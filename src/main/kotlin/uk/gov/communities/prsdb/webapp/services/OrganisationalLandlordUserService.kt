package uk.gov.communities.prsdb.webapp.services

import jakarta.transaction.Transactional
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordUser
import uk.gov.communities.prsdb.webapp.database.entity.PrsdbUser
import uk.gov.communities.prsdb.webapp.database.repository.OrganisationalLandlordUserRepository
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException

@PrsdbWebService
class OrganisationalLandlordUserService(
    private val organisationalLandlordUserRepository: OrganisationalLandlordUserRepository,
    private val userToOrgLandlordUserService: UserToOrgLandlordUserService,
) {
    @Transactional
    fun createOrganisationalLandlordUser(
        organisationalLandlord: OrganisationalLandlord,
        baseUser: PrsdbUser,
        name: String,
        email: String,
        role: OrganisationalLandlordUserRole,
    ): OrganisationalLandlordUser =
        organisationalLandlordUserRepository.save(
            OrganisationalLandlordUser(organisationalLandlord, baseUser, name, email, role),
        )

    fun getOrganisationalLandlordUsers(organisationalLandlord: OrganisationalLandlord): List<OrganisationalLandlordUser> =
        organisationalLandlordUserRepository.findByOrganisationalLandlord(organisationalLandlord)

    fun getOrganisationalLandlordUserOrNull(id: Long): OrganisationalLandlordUser? =
        organisationalLandlordUserRepository.findById(id).orElse(null)

    fun getOrganisationalLandlordUserInOrganisationOrNull(
        organisationalLandlordId: Long,
        organisationalLandlordUserId: Long,
    ): OrganisationalLandlordUser? =
        getOrganisationalLandlordUserOrNull(organisationalLandlordUserId)
            ?.takeIf { it.organisationalLandlord.id == organisationalLandlordId }

    fun getOrganisationalLandlordUserInOrganisationByBaseUserId(
        organisationalLandlordId: Long,
        baseUserId: String,
    ): OrganisationalLandlordUser =
        organisationalLandlordUserRepository
            .findByBaseUser_Id(baseUserId)
            .singleOrNull { it.organisationalLandlord.id == organisationalLandlordId }
            ?: throw PrsdbWebException(
                "No organisational landlord user found with base user id $baseUserId in organisation $organisationalLandlordId",
            )

    fun getCurrentUserIsAuthorizedToEditRecordOfOtherUser(otherOrganisationalLandlordUserId: Long): Boolean {
        val currentUser = userToOrgLandlordUserService.getOrganisationalLandlordUserForCurrentUser() ?: return false
        if (currentUser.role != OrganisationalLandlordUserRole.ADMIN) {
            return false
        }
        if (currentUser.id == otherOrganisationalLandlordUserId) {
            return false
        }

        return getOrganisationalLandlordUserInOrganisationOrNull(
            currentUser.organisationalLandlord.id,
            otherOrganisationalLandlordUserId,
        ) != null
    }

    @Transactional
    fun updateRole(
        id: Long,
        role: OrganisationalLandlordUserRole,
    ) {
        val user =
            getOrganisationalLandlordUserOrNull(id)
                ?: throw PrsdbWebException("No organisational landlord user found with id $id")
        user.role = role
        organisationalLandlordUserRepository.save(user)
    }

    @Transactional
    fun removeOrganisationalLandlordUser(id: Long) {
        val user =
            getOrganisationalLandlordUserOrNull(id)
                ?: throw PrsdbWebException("No organisational landlord user found with id $id")
        organisationalLandlordUserRepository.delete(user)
    }
}
