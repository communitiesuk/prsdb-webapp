package uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix

import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.LettingAgentAccess
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordUser
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails

class PropertyNotificationMatrix {
    companion object {
        /**
         * Given the response from current acting user services, determine who the sender of this email should be.
         */
        fun getSender(
            actingLandlord: Landlord,
            actingOrgLandlordUser: OrganisationalLandlordUser?,
            currentUser: RegisteredUserDetails,
        ): Sender =
            when (actingLandlord) {
                is IndividualLandlord -> {
                    IndividualLandlordSender(actingLandlord, currentUser)
                }

                is OrganisationalLandlord -> {
                    checkNotNull(actingOrgLandlordUser) {
                        "No organisational landlord user found for acting organisational landlord ${actingLandlord.id}"
                    }
                    if (actingOrgLandlordUser.role == OrganisationalLandlordUserRole.ADMIN) {
                        OrgLandlordAdminSender(actingLandlord, actingOrgLandlordUser, currentUser)
                    } else {
                        OrgLandlordEditorSender(actingLandlord, actingOrgLandlordUser, currentUser)
                    }
                }

                else -> {
                    throw IllegalStateException("Unsupported landlord type ${actingLandlord::class.simpleName}")
                }
            }

        /**
         * Given a sender of an email, determine what types of recipient this email should go to.
         * This method returns every possible recipient type, eg an individual landlord could email everyone
         * except another user in their org, since they are not in an org.
         */
        private fun getPossibleRecipientTypesFor(sender: Sender): List<RecipientType> =
            RecipientType.entries.filterNot { recipientType ->
                when (sender) {
                    is IndividualLandlordSender -> {
                        recipientType == RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG ||
                            recipientType == RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG
                    }

                    is LettingAgentSender -> {
                        recipientType == RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG ||
                            recipientType == RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG ||
                            recipientType == RecipientType.OTHER_LETTING_AGENT
                    }

                    else -> {
                        false
                    }
                }
            }

        fun recipientIsLettingAgent(recipientType: RecipientType): Boolean = recipientType == RecipientType.OTHER_LETTING_AGENT

        fun recipientIsOrgEditor(recipientType: RecipientType): Boolean =
            recipientType == RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG ||
                recipientType == RecipientType.ORG_EDITOR_OTHER_LANDLORD

        /**
         * Given a sender, get every recipient to message, paired with the recipient type they were found for.
         * Letting agents and org editors are left out unless they're included.
         */
        fun getRecipients(
            sender: Sender,
            propertyOwnership: PropertyOwnership,
            lettingAgentAccess: LettingAgentAccess?,
            includeLettingAgentRecipients: Boolean = false,
            includeOrgEditorRecipients: Boolean = false,
        ): List<Pair<RecipientType, Recipient>> =
            getPossibleRecipientTypesFor(sender)
                .filterNot { !includeLettingAgentRecipients && recipientIsLettingAgent(it) }
                .filterNot { !includeOrgEditorRecipients && recipientIsOrgEditor(it) }
                .flatMap { recipientType ->
                    getRecipientsForRecipientType(sender, recipientType, propertyOwnership, lettingAgentAccess)
                        .map { recipientType to it }
                }

        /**
         * Given a recipient type and the sender, get a list of name/emails to message.
         */
        private fun getRecipientsForRecipientType(
            sender: Sender,
            recipientType: RecipientType,
            propertyOwnership: PropertyOwnership,
            lettingAgentAccess: LettingAgentAccess?,
        ): List<Recipient> {
            val actingLandlord: Landlord? =
                when (sender) {
                    is IndividualLandlordSender -> sender.landlord
                    is OrgLandlordAdminSender -> sender.landlord
                    is OrgLandlordEditorSender -> sender.landlord
                    is LettingAgentSender -> null
                }
            val actingOrgLandlordUser: OrganisationalLandlordUser? =
                when (sender) {
                    is OrgLandlordAdminSender -> sender.orgLandlordUser
                    is OrgLandlordEditorSender -> sender.orgLandlordUser
                    else -> null
                }
            val otherLandlords =
                if (actingLandlord != null) {
                    propertyOwnership.otherLandlordsTo(actingLandlord)
                } else {
                    propertyOwnership.landlords
                }
            val otherIndividualLandlords = otherLandlords.filterIsInstance<IndividualLandlord>()
            val otherOrganisationalLandlords = otherLandlords.filterIsInstance<OrganisationalLandlord>()

            val recipients: List<Recipient> =
                when (recipientType) {
                    RecipientType.YOURSELF -> {
                        when (sender) {
                            // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
                            is IndividualLandlordSender -> {
                                listOf(Recipient(sender.currentUser.name, sender.currentUser.email.orAdsUserSentinel()))
                            }

                            is OrgLandlordAdminSender -> {
                                listOf(Recipient(sender.currentUser.name, sender.currentUser.email.orAdsUserSentinel()))
                            }

                            is OrgLandlordEditorSender -> {
                                listOf(Recipient(sender.currentUser.name, sender.currentUser.email.orAdsUserSentinel()))
                            }

                            is LettingAgentSender -> {
                                listOf(Recipient(null, sender.email))
                            }
                        }
                    }

                    RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG -> {
                        if (actingLandlord is OrganisationalLandlord && actingOrgLandlordUser != null) {
                            actingLandlord.adminRecipientsMinus(actingOrgLandlordUser)
                        } else {
                            emptyList()
                        }
                    }

                    RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG -> {
                        if (actingLandlord is OrganisationalLandlord && actingOrgLandlordUser != null) {
                            actingLandlord.editorRecipientsMinus(actingOrgLandlordUser)
                        } else {
                            emptyList()
                        }
                    }

                    RecipientType.ORG_SHARED_EMAIL_ADDRESS -> {
                        if (actingLandlord is OrganisationalLandlord) {
                            actingLandlord.orgEmailRecipients()
                        } else {
                            emptyList()
                        }
                    }

                    // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
                    RecipientType.INDIVIDUAL_OTHER_LANDLORD -> {
                        otherIndividualLandlords.map { Recipient(it.name, it.email.orAdsUserSentinel()) }
                    }

                    RecipientType.ORG_ADMIN_OTHER_LANDLORD -> {
                        otherOrganisationalLandlords.flatMap { it.adminRecipients() }
                    }

                    RecipientType.ORG_EDITOR_OTHER_LANDLORD -> {
                        otherOrganisationalLandlords.flatMap { it.editorRecipients() }
                    }

                    RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD -> {
                        otherOrganisationalLandlords.flatMap { it.orgEmailRecipients() }
                    }

                    RecipientType.OTHER_LETTING_AGENT -> {
                        listOfNotNull(lettingAgentAccess?.let { Recipient(null, it.invitedEmail) })
                    }
                }

            return recipients
        }

        fun getUpdaterName(
            sender: Sender,
            recipientType: RecipientType,
        ): String {
            if (recipientType == RecipientType.YOURSELF) {
                return "you"
            }

            val isInYourOrg =
                recipientType == RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG ||
                    recipientType == RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG

            return when (sender) {
                is IndividualLandlordSender -> sender.landlord.name
                is OrgLandlordAdminSender -> if (isInYourOrg) sender.currentUser.name else sender.landlord.name
                is OrgLandlordEditorSender -> if (isInYourOrg) sender.currentUser.name else sender.landlord.name
                is LettingAgentSender -> "your letting agent"
            }
        }

        fun OrganisationalLandlord.adminRecipients(): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).map { Recipient(it.name, it.email) }

        fun OrganisationalLandlord.adminRecipientsMinus(organisationalLandlordUser: OrganisationalLandlordUser): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.ADMIN)
                .filterNot {
                    it.id == organisationalLandlordUser.id
                }.map { Recipient(it.name, it.email) }

        fun OrganisationalLandlord.editorRecipients(): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.EDITOR).map { Recipient(it.name, it.email) }

        fun OrganisationalLandlord.editorRecipientsMinus(organisationalLandlordUser: OrganisationalLandlordUser): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.EDITOR)
                .filterNot {
                    it.id == organisationalLandlordUser.id
                }.map { Recipient(it.name, it.email) }

        fun OrganisationalLandlord.orgEmailRecipients(): List<Recipient> = listOf(Recipient(name, wholeOrgEmail))
    }

    sealed class Sender

    data class IndividualLandlordSender(
        val landlord: IndividualLandlord,
        val currentUser: RegisteredUserDetails,
    ) : Sender()

    data class OrgLandlordAdminSender(
        val landlord: OrganisationalLandlord,
        val orgLandlordUser: OrganisationalLandlordUser,
        val currentUser: RegisteredUserDetails,
    ) : Sender()

    data class OrgLandlordEditorSender(
        val landlord: OrganisationalLandlord,
        val orgLandlordUser: OrganisationalLandlordUser,
        val currentUser: RegisteredUserDetails,
    ) : Sender()

    data class LettingAgentSender(
        val email: String,
    ) : Sender()

    enum class RecipientType {
        YOURSELF,

        ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
        ORG_LANDLORD_EDITOR_IN_YOUR_ORG,
        ORG_SHARED_EMAIL_ADDRESS,

        // Any individual landlord that isn't the person making the change.
        // Normally their joint landlords, but if the change is made by a letting agent this'll just be any landlord.
        INDIVIDUAL_OTHER_LANDLORD,
        ORG_ADMIN_OTHER_LANDLORD,
        ORG_EDITOR_OTHER_LANDLORD,
        ORG_SHARED_EMAIL_OTHER_LANDLORD,

        OTHER_LETTING_AGENT,
    }
}
