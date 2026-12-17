package uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix.IndividualLandlordUpdater
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix.LettingAgentUpdater
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix.OrgLandlordAdminUpdater
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix.OrgLandlordEditorUpdater
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix.RecipientType
import uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices.PropertyNotificationMatrix.Updater
import uk.gov.communities.prsdb.webapp.services.CurrentUserService.RegisteredUserDetails
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLettingAgentData

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PropertyNotificationMatrixTests {
    enum class UpdaterType {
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
    fun `getUpdaterFromCurrentRegisteredLandlord returns IndividualLandlordUpdater for an individual landlord`() {
        // Act
        val updater = Updater.getUpdaterFromCurrentRegisteredLandlord(actingIndividual, null, currentUser)

        // Assert
        assertEquals(IndividualLandlordUpdater(actingIndividual, currentUser), updater)
    }

    @Test
    fun `getUpdaterFromCurrentRegisteredLandlord returns OrgLandlordAdminUpdater for an organisational landlord admin`() {
        // Act
        val updater = Updater.getUpdaterFromCurrentRegisteredLandlord(actingOrg, actingAdmin, currentUser)

        // Assert
        assertEquals(OrgLandlordAdminUpdater(actingOrg, actingAdmin, currentUser), updater)
    }

    @Test
    fun `getUpdaterFromCurrentRegisteredLandlord returns OrgLandlordEditorUpdater for an organisational landlord editor`() {
        // Act
        val updater = Updater.getUpdaterFromCurrentRegisteredLandlord(actingOrg, actingEditor, currentUser)

        // Assert
        assertEquals(OrgLandlordEditorUpdater(actingOrg, actingEditor, currentUser), updater)
    }

    @Test
    fun `getUpdaterFromCurrentRegisteredLandlord throws for an organisational landlord with no organisational landlord user`() {
        // Act, Assert
        assertThrows<IllegalStateException> { Updater.getUpdaterFromCurrentRegisteredLandlord(actingOrg, null, currentUser) }
    }

    @ParameterizedTest(name = "{0} -> {1}: display updater = {2}")
    @CsvSource(
        "INDIVIDUAL_LANDLORD, YOURSELF, You",
        "INDIVIDUAL_LANDLORD, INDIVIDUAL_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_ADMIN_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_EDITOR_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, ORG_SHARED_EMAIL_OTHER_LANDLORD, Acting Individual",
        "INDIVIDUAL_LANDLORD, OTHER_LETTING_AGENT, Acting Individual",
        "ORG_LANDLORD_ADMIN, YOURSELF, You",
        "ORG_LANDLORD_ADMIN, ORG_LANDLORD_ADMIN_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_ADMIN, ORG_LANDLORD_EDITOR_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_ADMIN, YOUR_ORG_SHARED_EMAIL_ADDRESS, Current User",
        "ORG_LANDLORD_ADMIN, INDIVIDUAL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, ORG_ADMIN_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, ORG_EDITOR_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, ORG_SHARED_EMAIL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_ADMIN, OTHER_LETTING_AGENT, Acting Org",
        "ORG_LANDLORD_EDITOR, YOURSELF, You",
        "ORG_LANDLORD_EDITOR, ORG_LANDLORD_ADMIN_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_EDITOR, ORG_LANDLORD_EDITOR_IN_YOUR_ORG, Current User",
        "ORG_LANDLORD_EDITOR, YOUR_ORG_SHARED_EMAIL_ADDRESS, Current User",
        "ORG_LANDLORD_EDITOR, INDIVIDUAL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, ORG_ADMIN_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, ORG_EDITOR_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, ORG_SHARED_EMAIL_OTHER_LANDLORD, Acting Org",
        "ORG_LANDLORD_EDITOR, OTHER_LETTING_AGENT, Acting Org",
        "LETTING_AGENT, YOURSELF, You",
        "LETTING_AGENT, INDIVIDUAL_OTHER_LANDLORD, Your letting agent",
        "LETTING_AGENT, ORG_ADMIN_OTHER_LANDLORD, Your letting agent",
        "LETTING_AGENT, ORG_EDITOR_OTHER_LANDLORD, Your letting agent",
        "LETTING_AGENT, ORG_SHARED_EMAIL_OTHER_LANDLORD, Your letting agent",
    )
    fun `getDisplayUpdater returns the expected display updater for each updater and recipient type`(
        updaterType: UpdaterType,
        recipientType: RecipientType,
        expectedDisplayUpdater: String,
    ) {
        // Act
        val displayUpdater = PropertyNotificationMatrix.getDisplayUpdater(updaterFor(updaterType), recipientType)

        // Assert
        assertEquals(expectedDisplayUpdater, displayUpdater)
    }

    @ParameterizedTest(name = "{0} -> {1}: display updater = {2}")
    @CsvSource(
        "INDIVIDUAL_LANDLORD, YOURSELF, you",
        "LETTING_AGENT, INDIVIDUAL_OTHER_LANDLORD, your letting agent",
    )
    fun `getDisplayUpdater does not capitalise the first letter when capitaliseFirst is false`(
        updaterType: UpdaterType,
        recipientType: RecipientType,
        expectedDisplayUpdater: String,
    ) {
        // Act
        val displayUpdater =
            PropertyNotificationMatrix.getDisplayUpdater(updaterFor(updaterType), recipientType, capitaliseFirst = false)

        // Assert
        assertEquals(expectedDisplayUpdater, displayUpdater)
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(
        "INDIVIDUAL_LANDLORD, ORG_LANDLORD_ADMIN_IN_YOUR_ORG",
        "INDIVIDUAL_LANDLORD, ORG_LANDLORD_EDITOR_IN_YOUR_ORG",
        "INDIVIDUAL_LANDLORD, YOUR_ORG_SHARED_EMAIL_ADDRESS",
        "LETTING_AGENT, ORG_LANDLORD_ADMIN_IN_YOUR_ORG",
        "LETTING_AGENT, ORG_LANDLORD_EDITOR_IN_YOUR_ORG",
        "LETTING_AGENT, YOUR_ORG_SHARED_EMAIL_ADDRESS",
        "LETTING_AGENT, OTHER_LETTING_AGENT",
    )
    fun `getDisplayUpdater throws for a recipient type the updater can't send to`(
        updaterType: UpdaterType,
        recipientType: RecipientType,
    ) {
        // Act, Assert
        assertThrows<IllegalArgumentException> {
            PropertyNotificationMatrix.getDisplayUpdater(updaterFor(updaterType), recipientType)
        }
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("recipientsMatrix")
    fun `getRecipients with all recipients included returns the expected recipients for each updater and recipient type`(
        updaterType: UpdaterType,
        recipientType: RecipientType,
        expectedRecipients: List<Pair<String?, String>>,
    ) {
        // Arrange
        val updater = updaterFor(updaterType)
        val propertyOwnership = propertyOwnershipFor(updater)
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = lettingAgentEmail, propertyOwnership = propertyOwnership)

        // Act
        val recipients =
            PropertyNotificationMatrix.getRecipients(
                updater,
                propertyOwnership,
                lettingAgentAccess,
                includeLettingAgentRecipients = true,
                includeOrgEditorRecipients = true,
            )

        // Assert
        assertEquals(
            expectedRecipients.map { (name, email) -> Recipient(name, email) }.sortedBy { it.email },
            recipients.filter { it.first == recipientType }.map { it.second }.sortedBy { it.email },
        )
    }

    @Test
    fun `getRecipients leaves out letting agents unless they are included`() {
        // Arrange
        val updater = updaterFor(UpdaterType.ORG_LANDLORD_ADMIN)
        val propertyOwnership = propertyOwnershipFor(updater)
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = lettingAgentEmail, propertyOwnership = propertyOwnership)
        val allRecipients =
            PropertyNotificationMatrix.getRecipients(
                updater,
                propertyOwnership,
                lettingAgentAccess,
                includeLettingAgentRecipients = true,
                includeOrgEditorRecipients = true,
            )

        // Act
        val recipients =
            PropertyNotificationMatrix.getRecipients(updater, propertyOwnership, lettingAgentAccess, includeOrgEditorRecipients = true)

        // Assert
        assertTrue(allRecipients.any { it.first == RecipientType.OTHER_LETTING_AGENT })
        assertEquals(allRecipients.filterNot { it.first == RecipientType.OTHER_LETTING_AGENT }, recipients)
    }

    @Test
    fun `getRecipients leaves out org editors unless they are included`() {
        // Arrange
        val updater = updaterFor(UpdaterType.ORG_LANDLORD_ADMIN)
        val propertyOwnership = propertyOwnershipFor(updater)
        val lettingAgentAccess =
            MockLettingAgentData.createLettingAgentAccess(invitedEmail = lettingAgentEmail, propertyOwnership = propertyOwnership)
        val orgEditorRecipientTypes =
            listOf(RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, RecipientType.ORG_EDITOR_OTHER_LANDLORD)
        val allRecipients =
            PropertyNotificationMatrix.getRecipients(
                updater,
                propertyOwnership,
                lettingAgentAccess,
                includeLettingAgentRecipients = true,
                includeOrgEditorRecipients = true,
            )

        // Act
        val recipients =
            PropertyNotificationMatrix.getRecipients(updater, propertyOwnership, lettingAgentAccess, includeLettingAgentRecipients = true)

        // Assert
        assertTrue(orgEditorRecipientTypes.all { type -> allRecipients.any { it.first == type } })
        assertEquals(allRecipients.filterNot { it.first in orgEditorRecipientTypes }, recipients)
    }

    @Test
    fun `getRecipients keeps only the earliest recipient type when an email is found more than once`() {
        // Arrange
        val orgWithAdminUsingContactEmail =
            MockLandlordData.createOrgLandlord(
                name = "Acting Org",
                email = "contact@acting-org.example.com",
                registrantName = "Acting Admin",
                registrantEmail = "acting.admin@example.com",
                registrantRole = OrganisationalLandlordUserRole.ADMIN,
            )
        val actingAdmin = orgWithAdminUsingContactEmail.getUsersWithRole(OrganisationalLandlordUserRole.ADMIN).single().withId(301)
        createOrgUser(
            orgWithAdminUsingContactEmail,
            302,
            "Contact Admin",
            "contact@acting-org.example.com",
            OrganisationalLandlordUserRole.ADMIN,
        )
        val propertyOwnership =
            MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(orgWithAdminUsingContactEmail))

        // Act
        val recipients =
            PropertyNotificationMatrix.getRecipients(
                OrgLandlordAdminUpdater(orgWithAdminUsingContactEmail, actingAdmin, currentUser),
                propertyOwnership,
                null,
            )

        // Assert
        assertEquals(
            listOf(
                RecipientType.YOURSELF to Recipient(currentUser.name, currentUser.email!!),
                RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG to Recipient("Contact Admin", "contact@acting-org.example.com"),
            ),
            recipients,
        )
    }

    private fun updaterFor(updaterType: UpdaterType): Updater =
        when (updaterType) {
            UpdaterType.INDIVIDUAL_LANDLORD -> IndividualLandlordUpdater(actingIndividual, currentUser)
            UpdaterType.ORG_LANDLORD_ADMIN -> OrgLandlordAdminUpdater(actingOrg, actingAdmin, currentUser)
            UpdaterType.ORG_LANDLORD_EDITOR -> OrgLandlordEditorUpdater(actingOrg, actingEditor, currentUser)
            UpdaterType.LETTING_AGENT -> LettingAgentUpdater(lettingAgentEmail)
        }

    private fun propertyOwnershipFor(updater: Updater): PropertyOwnership {
        val actingLandlord: Landlord? =
            when (updater) {
                is IndividualLandlordUpdater -> updater.landlord
                is OrgLandlordAdminUpdater -> updater.landlord
                is OrgLandlordEditorUpdater -> updater.landlord
                is LettingAgentUpdater -> null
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
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.YOURSELF, listOf(currentUserRecipient)),
            Arguments.of(
                UpdaterType.INDIVIDUAL_LANDLORD,
                RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
                emptyList<Pair<String?, String>>(),
            ),
            Arguments.of(
                UpdaterType.INDIVIDUAL_LANDLORD,
                RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG,
                emptyList<Pair<String?, String>>(),
            ),
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.YOUR_ORG_SHARED_EMAIL_ADDRESS, emptyList<Pair<String?, String>>()),
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(UpdaterType.INDIVIDUAL_LANDLORD, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.YOURSELF, listOf(currentUserRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, listOf(otherAdminRecipient)),
            Arguments.of(
                UpdaterType.ORG_LANDLORD_ADMIN,
                RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG,
                listOf(actingEditorRecipient, otherEditorRecipient),
            ),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.YOUR_ORG_SHARED_EMAIL_ADDRESS, listOf(actingOrgRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_ADMIN, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.YOURSELF, listOf(currentUserRecipient)),
            Arguments.of(
                UpdaterType.ORG_LANDLORD_EDITOR,
                RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG,
                listOf(actingAdminRecipient, otherAdminRecipient),
            ),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, listOf(otherEditorRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.YOUR_ORG_SHARED_EMAIL_ADDRESS, listOf(actingOrgRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(UpdaterType.ORG_LANDLORD_EDITOR, RecipientType.OTHER_LETTING_AGENT, listOf(lettingAgentRecipient)),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.YOURSELF, listOf(lettingAgentRecipient)),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.ORG_LANDLORD_ADMIN_IN_YOUR_ORG, emptyList<Pair<String?, String>>()),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.ORG_LANDLORD_EDITOR_IN_YOUR_ORG, emptyList<Pair<String?, String>>()),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.YOUR_ORG_SHARED_EMAIL_ADDRESS, emptyList<Pair<String?, String>>()),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.INDIVIDUAL_OTHER_LANDLORD, listOf(jointIndividualRecipient)),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.ORG_ADMIN_OTHER_LANDLORD, listOf(jointAdminRecipient)),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.ORG_EDITOR_OTHER_LANDLORD, listOf(jointEditorRecipient)),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.ORG_SHARED_EMAIL_OTHER_LANDLORD, listOf(jointOrgRecipient)),
            Arguments.of(UpdaterType.LETTING_AGENT, RecipientType.OTHER_LETTING_AGENT, emptyList<Pair<String?, String>>()),
        )
}
