package uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlordUser
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix.PropertyUpdatedByUserNotificationMatrix.IndividualLandlordSender
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix.PropertyUpdatedByUserNotificationMatrix.LettingAgentSender
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix.PropertyUpdatedByUserNotificationMatrix.OrgLandlordAdminSender
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix.PropertyUpdatedByUserNotificationMatrix.OrgLandlordEditorSender
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix.PropertyUpdatedByUserNotificationMatrix.RecipientType
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrix.PropertyUpdatedByUserNotificationMatrix.Sender
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLettingAgentData

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PropertyUpdatedByUserNotificationMatrixTests {
    enum class SenderType {
        INDIVIDUAL_LANDLORD,
        ORG_LANDLORD_ADMIN,
        ORG_LANDLORD_EDITOR,
        LETTING_AGENT,
    }

    private val currentUser = RegisteredUserDetails(name = "Current User", email = "current.user@example.com")

    private val actingIndividual =
        MockLandlordData.createIndividualLandlord(name = "Acting Individual", email = "acting.individual@example.com")

    private val actingOrg =
        MockLandlordData.createOrgLandlord(
            name = "Acting Org",
            email = "acting.org@example.com",
            registrantName = "Acting Admin",
            registrantEmail = "acting.admin@example.com",
            registrantRole = OrganisationalLandlordUserRole.ADMIN,
        )
    private val actingAdmin = actingOrg.getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).single().withId(101)
    private val otherAdmin =
        createOrgUser(actingOrg, 102, "Other Admin", "other.admin@example.com", OrganisationalLandlordUserRole.ADMIN)
    private val actingEditor =
        createOrgUser(actingOrg, 103, "Acting Editor", "acting.editor@example.com", OrganisationalLandlordUserRole.EDITOR)
    private val otherEditor =
        createOrgUser(actingOrg, 104, "Other Editor", "other.editor@example.com", OrganisationalLandlordUserRole.EDITOR)

    private val jointIndividual =
        MockLandlordData.createIndividualLandlord(name = "Joint Individual", email = "joint.individual@example.com")

    private val jointOrg =
        MockLandlordData.createOrgLandlord(
            name = "Joint Org",
            email = "joint.org@example.com",
            registrantName = "Joint Admin",
            registrantEmail = "joint.admin@example.com",
            registrantRole = OrganisationalLandlordUserRole.ADMIN,
        )
    private val jointAdmin = jointOrg.getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).single().withId(201)
    private val jointEditor =
        createOrgUser(jointOrg, 202, "Joint Editor", "joint.editor@example.com", OrganisationalLandlordUserRole.EDITOR)

    private val lettingAgentEmail = "letting.agent@example.com"

    @Test
    fun `getSender returns IndividualLandlordSender for an individual landlord`() {
        // Act
        val sender = PropertyUpdatedByUserNotificationMatrix.getSender(actingIndividual, null, currentUser)

        // Assert
        assertEquals(IndividualLandlordSender(actingIndividual, currentUser), sender)
    }

    @Test
    fun `getSender returns OrgLandlordAdminSender for an organisational landlord admin`() {
        // Act
        val sender = PropertyUpdatedByUserNotificationMatrix.getSender(actingOrg, actingAdmin, currentUser)

        // Assert
        assertEquals(OrgLandlordAdminSender(actingOrg, actingAdmin, currentUser), sender)
    }

    @Test
    fun `getSender returns OrgLandlordEditorSender for an organisational landlord editor`() {
        // Act
        val sender = PropertyUpdatedByUserNotificationMatrix.getSender(actingOrg, actingEditor, currentUser)

        // Assert
        assertEquals(OrgLandlordEditorSender(actingOrg, actingEditor, currentUser), sender)
    }

    @Test
    fun `getSender throws for an organisational landlord with no organisational landlord user`() {
        // Act, Assert
        assertThrows<IllegalStateException> { PropertyUpdatedByUserNotificationMatrix.getSender(actingOrg, null, currentUser) }
    }

    @ParameterizedTest(name = "{0} -> {1}: possible = {2}")
    @MethodSource("recipientTypeMatrix")
    fun `getPossibleRecipientTypesFor includes exactly the possible recipients for each updater`(
        senderType: SenderType,
        recipientType: RecipientType,
        isPossible: Boolean,
        isDefault: Boolean,
    ) {
        // Act
        val recipientTypes = PropertyUpdatedByUserNotificationMatrix.getPossibleRecipientTypesFor(senderFor(senderType))

        // Assert
        assertEquals(isPossible, recipientType in recipientTypes)
    }

    @ParameterizedTest(name = "{0} -> {1}: default = {3}")
    @MethodSource("recipientTypeMatrix")
    fun `getDefaultRecipientTypesFor includes exactly the default recipients for each updater`(
        senderType: SenderType,
        recipientType: RecipientType,
        isPossible: Boolean,
        isDefault: Boolean,
    ) {
        // Act
        val recipientTypes = PropertyUpdatedByUserNotificationMatrix.getDefaultRecipientTypesFor(senderFor(senderType))

        // Assert
        assertEquals(isDefault, recipientType in recipientTypes)
    }

    @ParameterizedTest(name = "{0} -> {1}: updater name = {2}")
    @CsvSource(
        "INDIVIDUAL_LANDLORD, YOURSELF, you",
        "INDIVIDUAL_LANDLORD, ORG_LANDLORD_ADMIN_IN_YOUR_ORG, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_LANDLORD_EDITOR_IN_YOUR_ORG, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_SHARED_EMAIL_ADDRESS, Acting Individual",
        "INDIVIDUAL_LANDLORD, INDIVIDUAL_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_ADMIN_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_EDITOR_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_SHARED_EMAIL_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, OTHER_LETTING_AGENT, Acting Individual",
        "ORG_LANDLORD_ADMIN, YOURSELF, you",
        "ORG_LANDLORD_ADMIN, ORG_LANDLORD_ADMIN_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_ADMIN, ORG_LANDLORD_EDITOR_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_ADMIN, ORG_SHARED_EMAIL_ADDRESS, Acting Org",
        "ORG_LANDLORD_ADMIN, INDIVIDUAL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, ORG_ADMIN_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, ORG_EDITOR_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, ORG_SHARED_EMAIL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, OTHER_LETTING_AGENT, Acting Org",
        "ORG_LANDLORD_EDITOR, YOURSELF, you",
        "ORG_LANDLORD_EDITOR, ORG_LANDLORD_ADMIN_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_EDITOR, ORG_LANDLORD_EDITOR_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_EDITOR, ORG_SHARED_EMAIL_ADDRESS, Acting Org",
        "ORG_LANDLORD_EDITOR, INDIVIDUAL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, ORG_ADMIN_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, ORG_EDITOR_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, ORG_SHARED_EMAIL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, OTHER_LETTING_AGENT, Acting Org",
        "LETTING_AGENT, YOURSELF, you",
        "LETTING_AGENT, ORG_LANDLORD_ADMIN_IN_YOUR_ORG, your letting agent",
        "LETTING_AGENT, ORG_LANDLORD_EDITOR_IN_YOUR_ORG, your letting agent",
        "LETTING_AGENT, ORG_SHARED_EMAIL_ADDRESS, your letting agent",
        "LETTING_AGENT, INDIVIDUAL_OTHER_LANDLORD, your letting agent",
        "LETTING_AGENT, ORG_ADMIN_OTHER_LANDLORD, your letting agent",
        "LETTING_AGENT, ORG_EDITOR_OTHER_LANDLORD, your letting agent",
        "LETTING_AGENT, ORG_SHARED_EMAIL_OTHER_LANDLORD, your letting agent",
        "LETTING_AGENT, OTHER_LETTING_AGENT, your letting agent",
    )
    fun `getUpdaterName returns the expected updater name for each updater and recipient type`(
        senderType: SenderType,
        recipientType: RecipientType,
        expectedUpdaterName: String,
    ) {
        // Act
        val updaterName = PropertyUpdatedByUserNotificationMatrix.getUpdaterName(senderFor(senderType), recipientType)

        // Assert
        assertEquals(expectedUpdaterName, updaterName)
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("recipientsMatrix")
    fun `getRecipientsForRecipientType returns the expected recipients for each updater and recipient type`(
        senderType: SenderType,
        recipientType: RecipientType,
        expectedRecipients: List<Pair<String?, String>>,
    ) {
        // Arrange
        val sender = senderFor(senderType)
        val propertyOwnership = propertyOwnershipFor(sender)
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = lettingAgentEmail, propertyOwnership = propertyOwnership)

        // Act
        val recipients =
            PropertyUpdatedByUserNotificationMatrix.getRecipientsForRecipientType(
                sender,
                recipientType,
                propertyOwnership,
                lettingAgentAccess,
            )

        // Assert
        assertEquals(
            expectedRecipients.map { (name, email) -> Recipient(name, email) }.sortedBy { it.email },
            recipients.sortedBy { it.email },
        )
    }

    private fun senderFor(senderType: SenderType): Sender =
        when (senderType) {
            SenderType.INDIVIDUAL_LANDLORD -> IndividualLandlordSender(actingIndividual, currentUser)
            SenderType.ORG_LANDLORD_ADMIN -> OrgLandlordAdminSender(actingOrg, actingAdmin, currentUser)
            SenderType.ORG_LANDLORD_EDITOR -> OrgLandlordEditorSender(actingOrg, actingEditor, currentUser)
            SenderType.LETTING_AGENT -> LettingAgentSender(lettingAgentEmail)
        }

    private fun propertyOwnershipFor(sender: Sender): PropertyOwnership {
        val actingLandlord: Landlord? =
            when (sender) {
                is IndividualLandlordSender -> sender.landlord
                is OrgLandlordAdminSender -> sender.landlord
                is OrgLandlordEditorSender -> sender.landlord
                is LettingAgentSender -> null
            }
        return MockLandlordData.createPropertyOwnership(
            landlords = listOfNotNull(actingLandlord, jointIndividual, jointOrg).toMutableSet(),
        )
    }

    private fun createOrgUser(
        organisationalLandlord: OrganisationalLandlord,
        id: Long,
        name: String,
        email: String,
        role: OrganisationalLandlordUserRole,
    ) = MockLandlordData
        .createOrganisationalLandlordUser(
            organisationalLandlord = organisationalLandlord,
            name = name,
            email = email,
            role = role,
        ).withId(id)

    private fun OrganisationalLandlordUser.withId(id: Long): OrganisationalLandlordUser {
        ReflectionTestUtils.setField(this, "id", id)
        return this
    }

    private val currentUserRecipient: Pair<String?, String> = currentUser.name to currentUser.email!!
    private val actingOrgRecipient: Pair<String?, String> = actingOrg.name to actingOrg.wholeOrgEmail
    private val actingAdminRecipient: Pair<String?, String> = actingAdmin.name to actingAdmin.email
    private val otherAdminRecipient: Pair<String?, String> = otherAdmin.name to otherAdmin.email
    private val actingEditorRecipient: Pair<String?, String> = actingEditor.name to actingEditor.email
    private val otherEditorRecipient: Pair<String?, String> = otherEditor.name to otherEditor.email
    private val jointIndividualRecipient: Pair<String?, String> = jointIndividual.name to jointIndividual.email!!
    private val jointOrgRecipient: Pair<String?, String> = jointOrg.name to jointOrg.wholeOrgEmail
    private val jointAdminRecipient: Pair<String?, String> = jointAdmin.name to jointAdmin.email
    private val jointEditorRecipient: Pair<String?, String> = jointEditor.name to jointEditor.email
    private val lettingAgentRecipient: Pair<String?, String> = null to lettingAgentEmail

    fun recipientsMatrix() =
        listOf(
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.YOURSELF, listOf(currentUserRecipient)),
            Arguments.of(
                SenderType.INDIVIDUAL_LANDLORD,
                RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
                emptyList<Pair<String?, String>>(),
            ),
            Arguments.of(
                SenderType.INDIVIDUAL_LANDLORD,
                RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG,
                emptyList<Pair<String?, String>>(),
            ),
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_SHARED_EMAIL_ADDRESS, emptyList<Pair<String?, String>>()),
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.YOURSELF, listOf(currentUserRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, listOf(otherAdminRecipient)),
            Arguments.of(
                SenderType.ORG_LANDLORD_ADMIN,
                RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG,
                listOf(actingEditorRecipient, otherEditorRecipient),
            ),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_SHARED_EMAIL_ADDRESS, listOf(actingOrgRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.YOURSELF, listOf(currentUserRecipient)),
            Arguments.of(
                SenderType.ORG_LANDLORD_EDITOR,
                RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
                listOf(actingAdminRecipient, otherAdminRecipient),
            ),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, listOf(otherEditorRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_SHARED_EMAIL_ADDRESS, listOf(actingOrgRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.YOURSELF, listOf(lettingAgentRecipient)),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, emptyList<Pair<String?, String>>()),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, emptyList<Pair<String?, String>>()),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_SHARED_EMAIL_ADDRESS, emptyList<Pair<String?, String>>()),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(SenderType.LETTING_AGENT, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
        )

    companion object {
        @JvmStatic
        fun recipientTypeMatrix() =
            listOf(
                // sender, recipientType, isPossible, isDefault
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.YOURSELF, true, true),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, false, false),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, false, false),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_SHARED_EMAIL_ADDRESS, true, true),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.INDIVIDUAL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_ADMIN_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_EDITOR_OTHER_LANDLORD, true, false),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.INDIVIDUAL_LANDLORD, RecipientType.OTHER_LETTING_AGENT, true, false),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.YOURSELF, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, true, false),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_SHARED_EMAIL_ADDRESS, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.INDIVIDUAL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_ADMIN_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_EDITOR_OTHER_LANDLORD, true, false),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_ADMIN, RecipientType.OTHER_LETTING_AGENT, true, false),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.YOURSELF, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, true, false),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_SHARED_EMAIL_ADDRESS, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.INDIVIDUAL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_ADMIN_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_EDITOR_OTHER_LANDLORD, true, false),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.ORG_LANDLORD_EDITOR, RecipientType.OTHER_LETTING_AGENT, true, false),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.YOURSELF, true, true),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, false, false),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, false, false),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_SHARED_EMAIL_ADDRESS, true, true),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.INDIVIDUAL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_ADMIN_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_EDITOR_OTHER_LANDLORD, true, false),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, true, true),
                Arguments.of(SenderType.LETTING_AGENT, RecipientType.OTHER_LETTING_AGENT, false, false),
            )
    }
}
