package uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices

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
         * Given an updater, determine what types of recipient the email should go to.
         * This method returns every possible recipient type, eg an individual landlord could email everyone
         * except another user in their org, since they are not in an org.
         */
        private fun getPossibleRecipientTypesFor(updater: Updater): List<RecipientType> {
            // When adding a new recipient type update this list.
            // Make sure you update the below filter to only return this recipient type in the appropriate cases.
            val possibleRecipientTypes =
                listOf(
                    RecipientType.YOURSELF,
                    RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
                    RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG,
                    RecipientType.YOUR_WHOLE_ORG_EMAIL,
                    RecipientType.INDIVIDUAL_OTHER_LANDLORD,
                    RecipientType.ORG_ADMIN_OTHER_LANDLORD,
                    RecipientType.ORG_EDITOR_OTHER_LANDLORD,
                    RecipientType.WHOLE_ORG_EMAIL_OTHER_LANDLORD,
                    RecipientType.LETTING_AGENT_NOT_YOU,
                )
            return possibleRecipientTypes.filter { recipientType ->
                when (updater) {
                    is IndividualLandlordUpdater -> {
                        recipientType != RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG &&
                            recipientType != RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG &&
                            recipientType != RecipientType.YOUR_WHOLE_ORG_EMAIL
                    }

                    is OrgLandlordAdminUpdater, is OrgLandlordEditorUpdater -> {
                        true
                    }

                    is LettingAgentUpdater -> {
                        recipientType != RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG &&
                            recipientType != RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG &&
                            recipientType != RecipientType.YOUR_WHOLE_ORG_EMAIL &&
                            recipientType != RecipientType.LETTING_AGENT_NOT_YOU
                    }
                }
            }
        }

        /**
         * Given an updater, get every recipient to message, paired with the recipient type they were found for.
         * Emails to letting agents or other org editors are left out unless they're included.
         *
         * addFilterRecipientTypes allows for passing a builder method for defining what recipients types to send to.
         * It's functionally a wrapper around a list of recipient types.
         *
         * If the same email (ignoring case) is found for more than one recipient type, only the one with the earliest recipient type is kept.
         */
        fun getRecipients(
            updater: Updater,
            propertyOwnership: PropertyOwnership,
            lettingAgentAccess: LettingAgentAccess?,
            addFilterRecipientTypes: RecipientTypeBuilder.() -> Unit = { defaultRecipients() },
        ): List<Pair<RecipientType, Recipient>> {
            val recipientTypeBuilder = RecipientTypeBuilder()
            recipientTypeBuilder.addFilterRecipientTypes()
            val recipientTypes = recipientTypeBuilder.toRecipientTypeList()

            return getPossibleRecipientTypesFor(updater)
                .filter { recipientTypes.contains(it) }
                .flatMap { recipientType ->
                    getRecipientsForRecipientType(updater, recipientType, propertyOwnership, lettingAgentAccess)
                        .map { recipientType to it }
                }.sortedBy { (recipientType, _) -> recipientType.ordinal }
                // TODO: PDJB-1952: Make sure an ADS user won't receive the same letter twice
                .distinctBy { (_, recipient) -> recipient.email.lowercase() }
        }

        /**
         * Small builder class for construction a list of recipient types
         */
        class RecipientTypeBuilder(
            var recipientTypes: List<RecipientType> = emptyList(),
        ) {
            private fun addRecipientTypes(vararg recipientTypes: RecipientType) {
                this.recipientTypes += recipientTypes.toList()
            }

            fun defaultRecipients() {
                addRecipientTypes(
                    RecipientType.YOURSELF,
                    RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
                    RecipientType.YOUR_WHOLE_ORG_EMAIL,
                    RecipientType.INDIVIDUAL_OTHER_LANDLORD,
                    RecipientType.ORG_ADMIN_OTHER_LANDLORD,
                    RecipientType.WHOLE_ORG_EMAIL_OTHER_LANDLORD,
                )
            }

            fun andOrgEditors() {
                addRecipientTypes(RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, RecipientType.ORG_EDITOR_OTHER_LANDLORD)
            }

            fun andLettingAgents() {
                addRecipientTypes(RecipientType.LETTING_AGENT_NOT_YOU)
            }

            fun toRecipientTypeList() = recipientTypes.toList()
        }

        /**
         * Given a recipient type and the updater, get a list of name/emails to message.
         */
        private fun getRecipientsForRecipientType(
            updater: Updater,
            recipientType: RecipientType,
            propertyOwnership: PropertyOwnership,
            lettingAgentAccess: LettingAgentAccess?,
        ): List<Recipient> {
            val actingLandlord: Landlord? =
                when (updater) {
                    is IndividualLandlordUpdater -> updater.landlord
                    is OrgLandlordAdminUpdater -> updater.landlord
                    is OrgLandlordEditorUpdater -> updater.landlord
                    is LettingAgentUpdater -> null
                }
            val actingOrgLandlordUser: OrganisationalLandlordUser? =
                when (updater) {
                    is OrgLandlordAdminUpdater -> updater.orgLandlordUser
                    is OrgLandlordEditorUpdater -> updater.orgLandlordUser
                    is IndividualLandlordUpdater -> null
                    is LettingAgentUpdater -> null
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
                        when (updater) {
                            // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
                            is IndividualLandlordUpdater -> {
                                listOf(Recipient(updater.landlord.name, updater.landlord.email.orAdsUserSentinel()))
                            }

                            is OrgLandlordAdminUpdater -> {
                                listOf(Recipient(updater.orgLandlordUser.name, updater.orgLandlordUser.email))
                            }

                            is OrgLandlordEditorUpdater -> {
                                listOf(Recipient(updater.orgLandlordUser.name, updater.orgLandlordUser.email))
                            }

                            is LettingAgentUpdater -> {
                                listOf(Recipient(null, updater.email))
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

                    RecipientType.YOUR_WHOLE_ORG_EMAIL -> {
                        if (actingLandlord is OrganisationalLandlord) {
                            actingLandlord.wholeOrgEmailRecipients()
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

                    RecipientType.WHOLE_ORG_EMAIL_OTHER_LANDLORD -> {
                        otherOrganisationalLandlords.flatMap { it.wholeOrgEmailRecipients() }
                    }

                    RecipientType.LETTING_AGENT_NOT_YOU -> {
                        listOfNotNull(lettingAgentAccess?.let { Recipient(null, it.invitedEmail) })
                    }
                }

            return recipients
        }

        fun getDisplayedUpdater(
            updater: Updater,
            recipientType: RecipientType,
            capitaliseFirst: Boolean = true,
        ): String {
            require(recipientType in getPossibleRecipientTypesFor(updater)) {
                "${updater::class.simpleName} can't send to recipient type $recipientType"
            }

            if (recipientType == RecipientType.YOURSELF) {
                return "you".capitaliseFirstIf(capitaliseFirst)
            }

            val isInYourOrg =
                recipientType == RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG ||
                    recipientType == RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG ||
                    recipientType == RecipientType.YOUR_WHOLE_ORG_EMAIL

            return when (updater) {
                is IndividualLandlordUpdater -> updater.landlord.name
                is OrgLandlordAdminUpdater -> if (isInYourOrg) updater.currentUser.name else updater.landlord.name
                is OrgLandlordEditorUpdater -> if (isInYourOrg) updater.currentUser.name else updater.landlord.name
                is LettingAgentUpdater -> "your letting agent".capitaliseFirstIf(capitaliseFirst)
            }
        }

        private fun String.capitaliseFirstIf(capitaliseFirst: Boolean): String =
            if (capitaliseFirst) replaceFirstChar { it.uppercase() } else this

        private fun OrganisationalLandlord.adminRecipients(): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).map { Recipient(it.name, it.email) }

        private fun OrganisationalLandlord.adminRecipientsMinus(organisationalLandlordUser: OrganisationalLandlordUser): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.ADMIN)
                .filterNot {
                    it.id == organisationalLandlordUser.id
                }.map { Recipient(it.name, it.email) }

        private fun OrganisationalLandlord.editorRecipients(): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.EDITOR).map { Recipient(it.name, it.email) }

        private fun OrganisationalLandlord.editorRecipientsMinus(organisationalLandlordUser: OrganisationalLandlordUser): List<Recipient> =
            getUsersWithRole(OrganisationalLandlordUserRole.EDITOR)
                .filterNot {
                    it.id == organisationalLandlordUser.id
                }.map { Recipient(it.name, it.email) }

        private fun OrganisationalLandlord.wholeOrgEmailRecipients(): List<Recipient> = listOf(Recipient(name, wholeOrgEmail))
    }

    sealed class Updater {
        companion object {
            /**
             * Given the response from current acting user services, construct an updater from this information.
             */
            fun getUpdaterFromCurrentRegisteredLandlord(
                actingLandlord: Landlord,
                actingOrgLandlordUser: OrganisationalLandlordUser?,
                currentUser: RegisteredUserDetails,
            ): Updater =
                when (actingLandlord) {
                    is IndividualLandlord -> {
                        IndividualLandlordUpdater(actingLandlord, currentUser)
                    }

                    is OrganisationalLandlord -> {
                        checkNotNull(actingOrgLandlordUser) {
                            "No organisational landlord user found for acting organisational landlord ${actingLandlord.id}"
                        }
                        if (actingOrgLandlordUser.role == OrganisationalLandlordUserRole.ADMIN) {
                            OrgLandlordAdminUpdater(actingLandlord, actingOrgLandlordUser, currentUser)
                        } else {
                            OrgLandlordEditorUpdater(actingLandlord, actingOrgLandlordUser, currentUser)
                        }
                    }

                    else -> {
                        throw IllegalStateException("Unsupported landlord type ${actingLandlord::class.simpleName}")
                    }
                }

            /**
             * Given you know a letting agent made the change, construct an updater from their access
             */
            fun getUpdaterFromLettingAgentAccess(lettingAgentAccess: LettingAgentAccess): Updater =
                LettingAgentUpdater(lettingAgentAccess.invitedEmail)
        }
    }

    data class IndividualLandlordUpdater(
        val landlord: IndividualLandlord,
        val currentUser: RegisteredUserDetails,
    ) : Updater()

    data class OrgLandlordAdminUpdater(
        val landlord: OrganisationalLandlord,
        val orgLandlordUser: OrganisationalLandlordUser,
        val currentUser: RegisteredUserDetails,
    ) : Updater()

    data class OrgLandlordEditorUpdater(
        val landlord: OrganisationalLandlord,
        val orgLandlordUser: OrganisationalLandlordUser,
        val currentUser: RegisteredUserDetails,
    ) : Updater()

    data class LettingAgentUpdater(
        val email: String,
    ) : Updater()

    /**
     * The recipient is worded in terms of their relation to who (or what) was the updater.
     * If you are the updater, we can email yourself, admins in your org, joint (other) landlords etc.
     *
     * Note for a given notification we'll make sure to only send one email to each email address, even if they match two recipient types.
     * So eg if somebody uses the same email for org main contact and an admin then we'll only send to that email once.
     * We break ties like this by using the recipient type with the lower enum ordinal, so be careful reordering this.
     * So, we order this enum as the most specific potential recipient first. eg we always want to make sure yourself is a recipient.
     */
    enum class RecipientType {
        /**
         * The updater.
         */
        YOURSELF,

        /**
         * An admin in the same organisation as the updater, if applicable.
         */
        ORG_LANDLORD_ADMIN_IN_YOUR_ORG,

        /**
         * An editor in the same organisation as the updater, if applicable.
         */
        ORG_LANDLORD_EDITOR_IN_YOUR_ORG,

        /**
         * The whole org email of the organisation associated with the updater, if applicable.
         */
        YOUR_WHOLE_ORG_EMAIL,

        /**
         * An individual landlord that is not the updater.
         * If the updater is a landlord, this will be joint individual landlords.
         * If the updater is a letting agent or the service, this will be any individual landlord on the property.
         */
        INDIVIDUAL_OTHER_LANDLORD,

        /**
         * An organisation landlord admin that is part of a landlord that is not the updater's landlord.
         * If the updater is a landlord, this will be joint organisation landlord admins.
         * If the updater is a letting agent or the service, this will be any organisational landlord admin on the property.
         */
        ORG_ADMIN_OTHER_LANDLORD,

        /**
         * An organisation landlord editor that is part of a landlord that is not the updater's landlord.
         * If the updater is a landlord, this will be joint organisation landlord editors.
         * If the updater is a letting agent or the service, this will be any organisational landlord editor on the property.
         */
        ORG_EDITOR_OTHER_LANDLORD,

        /**
         * The whole org email of any organisational landlord that is not the updater's landlord.
         * If the updater is a landlord, this will be joint organisational landlord whole org emails.
         * If the updater is a letting agent or the service, this will be any organisational whole org email on the property.
         */
        WHOLE_ORG_EMAIL_OTHER_LANDLORD,

        /**
         * The letting agent of the property, used when the updater is not the letting agent and we want to notify the letting agent.
         */
        LETTING_AGENT_NOT_YOU,
    }
}
