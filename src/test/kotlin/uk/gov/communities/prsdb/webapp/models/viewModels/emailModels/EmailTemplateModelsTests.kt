package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.communities.prsdb.webapp.constants.enums.LandlordDeactivationReason
import uk.gov.communities.prsdb.webapp.constants.enums.ReactivationTaskType
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.testHelpers.NotifyTemplateMetadataFactory
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLocalCouncilData
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import kotlin.String

class EmailTemplateModelsTests {
    @ParameterizedTest
    @CsvSource(
        "2026-10-30T14:38:42.082Z, 30 October 2026 at 2:38pm (GMT)",
        "2026-07-01T13:38:00Z, 1 July 2026 at 2:38pm (BST)",
        "2026-07-01T23:05:00Z, 2 July 2026 at 12:05am (BST)",
    )
    fun `manual intervention email formats payment creation time in UK time`(
        timestamp: String,
        expected: String,
    ) {
        val model =
            PaymentRequiresManualInterventionEmail(
                paymentId = "payment-id",
                paymentReference = "payment-reference",
                amountInPence = 2000,
                paymentCreatedAt = Instant.parse(timestamp),
                reason = "reason",
            )

        Assertions.assertEquals(expected, model.toHashMap()["payment created at"])
    }

    companion object {
        private fun createPropertyRegistrationConfirmationEmail(
            isOccupied: Boolean = true,
            jointLandlordEmails: List<String>? = null,
            isDelegatedToLettingAgent: Boolean = false,
            licenseProvideLater: Boolean = false,
            landlordReactivated: Boolean = false,
            paymentDetails: PropertyRegistrationConfirmationEmail.PaymentDetails? = null,
        ) = PropertyRegistrationConfirmationEmail(
            recipientName = "Alice Smith",
            singleLineAddress = "1 Street Name, AB1 2CD",
            multiLineAddress = "1 Street Name\nAB1 2CD",
            prn = "P-XXX-YYY",
            propertyUrl = "https://example.com/landlord/property-details/1",
            isOccupied = isOccupied,
            provideLaterDeadline = LocalDate.of(2027, 1, 2),
            jointLandlordEmails = jointLandlordEmails,
            isDelegatedToLettingAgent = isDelegatedToLettingAgent,
            licenseProvideLater = licenseProvideLater,
            landlordReactivated = landlordReactivated,
            paymentDetails = paymentDetails,
        )

        @JvmStatic
        private fun templateList() =
            listOf(
                EmailTemplateTestData(
                    LocalCouncilInvitationEmail(
                        MockLocalCouncilData.createLocalCouncil(),
                        URI("invitationUri"),
                    ),
                    "/emails/LocalCouncilInvitation.md",
                ),
                EmailTemplateTestData(
                    LocalCouncilInvitationCancellationEmail(MockLocalCouncilData.createLocalCouncil()),
                    "/emails/LocalCouncilInvitationCancellation.md",
                ),
                EmailTemplateTestData(
                    LocalCouncilAdminInvitationEmail(MockLocalCouncilData.createLocalCouncil(), URI("invitationUri")),
                    "/emails/LocalCouncilAdminInvitation.md",
                ),
                // TODO PDJB-2149: Remove this entry when the ACTIVE_INACTIVE flag is removed
                EmailTemplateTestData(
                    LandlordRegistrationConfirmationEmail("Jane Smith", "L-CCCC_CCCC", "prsdUrl"),
                    "/emails/LandlordRegistrationConfirmationBefore844.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    LandlordRegistrationConfirmationEmail(
                        "Jane Smith",
                        "L-CCCC_CCCC",
                        "prsdUrl",
                        scheduledDeactivationDate = LocalDate.of(2027, 2, 17),
                    ),
                    "/emails/LandlordRegistrationConfirmation.md",
                ),
                // TODO PDJB-2149: Remove this entry when the ACTIVE_INACTIVE flag is removed
                EmailTemplateTestData(
                    OrganisationalLandlordRegistrationConfirmationEmail(
                        registrantName = "Jill Jones",
                        organisationName = "Test Organisation Name",
                        lrn = "L-CCCC-CCCC",
                        prsdURL = "prsdUrl",
                        // TODO: PDJB-1828: Remove when the MULTI_USER_ORGANISATIONS flag is removed
                        isMultiUserOrganisationsEnabled = true,
                    ),
                    "/emails/OrganisationalLandlordRegistrationConfirmationBefore844.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    OrganisationalLandlordRegistrationConfirmationEmail(
                        registrantName = "Jill Jones",
                        organisationName = "Test Organisation Name",
                        lrn = "L-CCCC-CCCC",
                        prsdURL = "prsdUrl",
                        // TODO: PDJB-1828: Remove when the MULTI_USER_ORGANISATIONS flag is removed
                        isMultiUserOrganisationsEnabled = true,
                        scheduledDeactivationDate = LocalDate.of(2027, 2, 17),
                    ),
                    "/emails/OrganisationalLandlordRegistrationConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    OrganisationalLandlordDeregistrationConfirmationEmail(
                        registrantName = "Sam Smith",
                        organisationName = "Example Housing Association",
                    ),
                    "/emails/OrganisationalLandlordDeregistrationConfirmation.md",
                ),
                EmailTemplateTestData(
                    OrganisationalLandlordInvitationEmail(
                        inviterName = "Alex Admin",
                        organisationName = "Example Housing Association",
                        invitationUri = URI("https://example.com/landlord/accept-invitation?token=abc123"),
                    ),
                    "/emails/OrganisationalLandlordInvitation.md",
                ),
                EmailTemplateTestData(
                    OrganisationalLandlordInvitationAcceptedEmail(
                        recipientName = "Jane Smith",
                        roleName = "editor",
                        organisationName = "Example Organisation",
                        isAdmin = false,
                        dashboardUrl = URI("dashboardUrl"),
                    ),
                    "/emails/OrganisationalLandlordInvitationAccepted.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    OrganisationalLandlordInvitationAcceptedEmail(
                        recipientName = "Jane Smith",
                        roleName = "administrator",
                        organisationName = "Example Organisation",
                        isAdmin = true,
                        dashboardUrl = URI("dashboardUrl"),
                    ),
                    "/emails/OrganisationalLandlordInvitationAccepted.md",
                    allowExtraKeys = true,
                ),
                // TODO PDJB-1734: Remove this entry when the PAYMENTS flag is removed
                EmailTemplateTestData(
                    createPropertyRegistrationConfirmationEmail(
                        jointLandlordEmails = listOf("joint1@example.com", "joint2@example.com"),
                    ),
                    "/emails/PropertyRegistrationConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    createPropertyRegistrationConfirmationEmail(
                        paymentDetails =
                            PropertyRegistrationConfirmationEmail.PaymentDetails(
                                amountInPence = 1000,
                                paymentDate = LocalDate.of(2026, 10, 5),
                                renewalDate = LocalDate.of(2027, 3, 31),
                            ),
                    ),
                    "/emails/PropertyRegistrationConfirmationWithPayment.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    AutomatedPropertyDeactivationEmail(
                        landlordName = "James",
                        multiLineAddress = "Flat 1\n11 Elm Street\nLondon\nNE1 2EB",
                        prn = "P-XXX-YYY",
                        reactivationUrl = "https://example.test/landlord/reactivate",
                        reasons = listOf(ReactivationTaskType.GAS_SAFETY),
                        landlordDeactivated = true,
                    ),
                    "/emails/AutomatedPropertyDeactivation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    PropertyDeregistrationConfirmationEmail("James", "Flat 1\n11 Elm Street\nLondon\nNE1 2EB"),
                    "/emails/PropertyDeregistrationConfirmation.md",
                ),
                EmailTemplateTestData(
                    PropertyDeregistrationInviteeCancellationEmail(
                        "Flat 1\n11 Elm Drive\nReal Town\nLondon\nNW8 2DK",
                        "signInUrl",
                    ),
                    "/emails/PropertyDeregistrationInviteeCancellation.md",
                ),
                EmailTemplateTestData(
                    LandlordNoPropertiesDeregistrationConfirmationEmail("Alexander Smith"),
                    "/emails/LandlordNoPropertiesDeregistrationConfirmation.md",
                ),
                EmailTemplateTestData(
                    LandlordWithPropertiesDeregistrationConfirmationEmail(
                        fullName = "Alexander Smith",
                        propertyListMarkdown =
                            PropertyDetailsEmailSectionList(
                                listOf(
                                    PropertyDetailsEmailSection(
                                        propertyNumber = 1,
                                        "P-WWW-XXX",
                                        "1 Fake Street, Mirageville",
                                    ),
                                ),
                            ),
                    ),
                    "/emails/LandlordWithPropertiesDeregistrationConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    VirusScanUnsuccessfulEmail(
                        recipientName = "Jane Smith",
                        certificateType = "Gas safety certificate",
                        propertyAddress = "1 Street Name\nTown\nAB1 2CD",
                        dashboardUrl = "https://example.com/dashboard",
                    ),
                    "/emails/VirusScanUnsuccessful.md",
                ),
                // TODO PDJB-2468: Remove this when the EMAILS_INTERNAL_AUDIT flag is removed
                EmailTemplateTestData(
                    PropertyUpdateConfirmationBefore2465(
                        recipientName = "Lois",
                        singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        prn = "P-XXXX-YYYY",
                        updater = PropertyUpdater.JOINT_LANDLORD,
                        updatedBullets = listOf("The ownership type"),
                        propertyRecordUrl = "https://example.com/property/1",
                    ),
                    "/emails/PropertyUpdateConfirmationBefore2465.md",
                ),
                EmailTemplateTestData(
                    PropertyUpdateConfirmation(
                        recipientName = "Lois",
                        singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        prn = "P-XXXX-YYYY",
                        displayUpdater = "Jane Smith",
                        showResponsibleInset = true,
                        updatedBullets = listOf("The ownership type"),
                        propertyRecordUrl = "https://example.com/property/1",
                    ),
                    "/emails/PropertyUpdateConfirmation.md",
                ),
                EmailTemplateTestData(
                    PropertyUpdateConfirmation(
                        recipientName = null,
                        singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        prn = "P-XXXX-YYYY",
                        displayUpdater = "Jane Smith",
                        showResponsibleInset = false,
                        updatedBullets = listOf("The ownership type"),
                        propertyRecordUrl = "https://example.com/property/1",
                    ),
                    "/emails/PropertyUpdateConfirmationNoRecipientName.md",
                ),
                EmailTemplateTestData(
                    IndividualLandlordUpdateConfirmation("Jane Smith", "L-XXXX-XXXX", URI("dashboardUrl"), "thing you changed"),
                    "/emails/IndividualLandlordUpdateConfirmation.md",
                ),
                EmailTemplateTestData(
                    OrganisationalLandlordUpdateConfirmation(
                        "Jane Smith",
                        "Organisation name",
                        "L-XXXX-XXXX",
                        URI("dashboardUrl"),
                        "thing you changed",
                    ),
                    "/emails/OrganisationalLandlordUpdateConfirmation.md",
                ),
                EmailTemplateTestData(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = "landlordName",
                        multiLineAddress = "multi\nline\naddress",
                        registrationNumber =
                            RegistrationNumberDataModel(
                                type = RegistrationNumberType.PROPERTY,
                                number = 123456L,
                            ),
                        dashboardUrl = URI("dashboardUrl"),
                        newCertificateUrl = URI("newCertificateUrl"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = "1 January 2027",
                    ),
                    "/emails/ComplianceUpdatedConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = "landlordName",
                        multiLineAddress = "multi\nline\naddress",
                        registrationNumber =
                            RegistrationNumberDataModel(
                                type = RegistrationNumberType.PROPERTY,
                                number = 123456L,
                            ),
                        dashboardUrl = URI("dashboardUrl"),
                        newCertificateUrl = URI("newCertificateUrl"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_OCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        deadlineDate = "1 January 2027",
                    ),
                    "/emails/ComplianceExpiredOccupiedConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = "landlordName",
                        multiLineAddress = "multi\nline\naddress",
                        registrationNumber =
                            RegistrationNumberDataModel(
                                type = RegistrationNumberType.PROPERTY,
                                number = 123456L,
                            ),
                        dashboardUrl = URI("dashboardUrl"),
                        newCertificateUrl = URI("newCertificateUrl"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                    ),
                    "/emails/ComplianceExpiredUnoccupiedConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = "landlordName",
                        multiLineAddress = "multi\nline\naddress",
                        registrationNumber =
                            RegistrationNumberDataModel(
                                type = RegistrationNumberType.PROPERTY,
                                number = 123456L,
                            ),
                        dashboardUrl = URI("dashboardUrl"),
                        newCertificateUrl = URI("newCertificateUrl"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_EPC_OCCUPIED,
                        certificateType = "energy performance certificate (EPC)",
                        certificateTypeLabel = "Energy performance certificate (EPC)",
                    ),
                    "/emails/ComplianceExpiredOccupiedEpcConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = "landlordName",
                        multiLineAddress = "multi\nline\naddress",
                        registrationNumber =
                            RegistrationNumberDataModel(
                                type = RegistrationNumberType.PROPERTY,
                                number = 123456L,
                            ),
                        dashboardUrl = URI("dashboardUrl"),
                        newCertificateUrl = URI("newCertificateUrl"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = "1 January 2027",
                        isJointLandlord = true,
                    ),
                    "/emails/JointLandlordComplianceUpdatedConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    LocalCouncilRegistrationConfirmationEmail("councilName", "prsdUrl", isAdmin = true),
                    "/emails/LocalCouncilRegistrationConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    LocalCouncilUserDeletionEmail("councilName"),
                    "/emails/LocalCouncilUserDeletion.md",
                ),
                EmailTemplateTestData(
                    LocalCouncilUserDeletionInformAdminEmail("councilName", "email", "userName", "prsdUrl"),
                    "/emails/LocalCouncilUserDeletionAdminEmail.md",
                ),
                EmailTemplateTestData(
                    LocalCouncilUserInvitationInformAdminEmail("councilName", "email", "prsdURL"),
                    "/emails/LocalCouncilUserInvitationInformAdminEmail.md",
                ),
                EmailTemplateTestData(
                    IncompletePropertyReminderEmail("propertyAddress", 7, "prsdUrl"),
                    "/emails/IncompletePropertyReminder.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationEmail(
                        senderName = "John Smith",
                        propertyAddress = "1 Fake Street\nLondon",
                        singleLineAddress = "1 Fake Street, London",
                        invitationUri = URI("invitationUrl"),
                    ),
                    "/emails/JointLandlordInvitation.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationExpiryEmail(
                        recipientName = "Lois",
                        invitedEmail = "invited@example.com",
                        propertyAddress = "1 Fake Street\nLondon\nSW1A 1AA",
                        propertyRecordUri = URI("propertyRecordUrl"),
                        expiryDays = 28,
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordInvitationExpiry.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationCancellationInviteeEmail(
                        propertyAddress = "1 Fake Street, London",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordInvitationCancellationInvitee.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationCancellationCancellerEmail(
                        recipientName = "John Smith",
                        invitedEmail = "invitee@example.com",
                        propertyAddress = "1 Fake Street, London",
                        propertyRecordUrl = "https://example.com/property",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordInvitationCancellationCanceller.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationCancellationOtherLandlordEmail(
                        recipientName = "Jane Doe",
                        invitedEmail = "invitee@example.com",
                        propertyAddress = "1 Fake Street, London",
                        propertyRecordUrl = "https://example.com/property",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordInvitationCancellationOtherLandlord.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationRejectionEmail(
                        recipientName = "Lois Lane",
                        inviteeEmail = "invitee@example.com",
                        propertyAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        propertyRecordUrl = "https://example.com/property/42",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordInvitationRejection.md",
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationAcceptedEmail(
                        recipientName = "Jill",
                        propertyAddress = "Flat 1\n11 Elm Drive\nLondon\nNW2 2DK",
                        propertyRecordUrl = "https://example.com/property",
                        propertyRegistrationNumber = "P-GD47-39FX",
                        landlordReactivated = true,
                    ),
                    "/emails/JointLandlordInvitationAccepted.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    JointLandlordInvitationAcceptedOtherLandlordEmail(
                        recipientName = "Lois",
                        inviteeName = "Noel James",
                        propertyAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        propertyRecordUrl = "https://example.com/property",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordInvitationAcceptedOtherLandlord.md",
                ),
                EmailTemplateTestData(
                    SwitchToIndividualConfirmationEmail(
                        landlordName = "John Smith",
                        propertyAddress = "1 Fake Street, London",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/SwitchToIndividualConfirmation.md",
                ),
                EmailTemplateTestData(
                    SwapToIndividualNudgeEmail(
                        recipientName = "Lois",
                        propertyAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        propertyRecordUrl = "https://example.com/property",
                    ),
                    "/emails/SwapToIndividualNudge.md",
                ),
                EmailTemplateTestData(
                    JointLandlordYouLeftConfirmationAccountDeactivated(
                        recipientName = "Lois",
                        propertyAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        dashboardUrl = "https://example.com/landlord/dashboard",
                    ),
                    "/emails/JointLandlordYouLeftConfirmationAccountDeactivated.md",
                ),
                EmailTemplateTestData(
                    JointLandlordOtherLandlordLeftNotification(
                        leavingLandlord = "Alice",
                        notifiedLandlord = "Bob",
                        address = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        propertyRecordUrl = "https://example.com/property",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordOtherLandlordLeftNotification.md",
                ),
                EmailTemplateTestData(
                    JointLandlordPropertyReactivatedNotification(
                        recipientName = "Bob",
                        multiLineAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        registrationNumber = RegistrationNumberDataModel(RegistrationNumberType.PROPERTY, 123456L).toString(),
                        propertyRecordUrl = "https://example.com/property",
                    ),
                    "/emails/JointLandlordPropertyReactivatedNotification.md",
                ),
                // TODO PDJB-2149: Remove this entry when the ACTIVE_INACTIVE flag is removed
                EmailTemplateTestData(
                    JointLandlordOtherLandlordLeftNotification(
                        leavingLandlord = "Alice",
                        notifiedLandlord = "Bob",
                        address = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        propertyRecordUrl = "https://example.com/property",
                        prn = "P-XXXX-XXXX",
                        useBeforePdjb844Template = true,
                    ),
                    "/emails/JointLandlordOtherLandlordLeftNotificationBeforePdjb844.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    PropertyDeactivationConfirmationEmail(
                        recipientName = "Alice",
                        multiLineAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        registrationNumber = RegistrationNumberDataModel(RegistrationNumberType.PROPERTY, 123456L).toString(),
                        landlordDeactivated = false,
                        propertyRecordUrl = "https://example.com/property",
                    ),
                    "/emails/PropertyDeactivationConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    LandlordDeactivatedEmail(
                        recipientName = "Alice",
                        registrationNumber = RegistrationNumberDataModel(RegistrationNumberType.LANDLORD, 123456L).toString(),
                        reason = LandlordDeactivationReason.NO_PROPERTIES_REGISTERED,
                        dashboardUrl = "https://example.com/landlord/dashboard",
                    ),
                    "/emails/LandlordDeactivatedNoPropertiesRegistered.md",
                ),
                EmailTemplateTestData(
                    PropertyReactivationConfirmationEmail(
                        recipientName = "Alice Smith",
                        multiLineAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        registrationNumber = RegistrationNumberDataModel(RegistrationNumberType.PROPERTY, 123456L).toString(),
                        dashboardUrl = "https://example.com/landlord/dashboard",
                        hasJointLandlords = true,
                        landlordReactivated = true,
                    ),
                    "/emails/PropertyReactivationConfirmation.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    PropertyReactivationConfirmationEmail(
                        recipientName = "Alice Smith",
                        multiLineAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
                        registrationNumber = RegistrationNumberDataModel(RegistrationNumberType.PROPERTY, 123456L).toString(),
                        dashboardUrl = "https://example.com/landlord/dashboard",
                        hasJointLandlords = false,
                        landlordReactivated = false,
                        paymentDetails =
                            PropertyRegistrationConfirmationEmail.PaymentDetails(
                                amountInPence = 1000,
                                paymentDate = LocalDate.of(2026, 10, 5),
                                renewalDate = LocalDate.of(2027, 3, 31),
                            ),
                    ),
                    "/emails/PropertyReactivationConfirmationWithPayment.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    PropertyManagerAddedToPropertyEmail(
                        propertyManagerName = "James Smith",
                        propertyManagerEmail = "james.smith@example.com",
                        propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                        landlords = listOf("Jamie Jameson (jamie.jameson@example.com)", "Janie Jameson (janie.jameson@example.com)"),
                        gdsStartPageUrl = "https://example.test/gds-start-page",
                        privacyNoticeUrl = "https://example.com/landlord/privacy-notice",
                    ),
                    "/emails/PropertyManagerAddedToProperty.md",
                ),
                EmailTemplateTestData(
                    CancelDelegationLandlordConfirmationEmail(
                        landlordName = "Alice",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        prn = "P-XXXX-XXXX",
                        lettingAgentEmail = "agent@example.com",
                        propertyRecordUrl = "https://example.com/property",
                    ),
                    "/emails/CancelDelegationLandlordConfirmation.md",
                ),
                EmailTemplateTestData(
                    CancelDelegationJointLandlordNotificationEmail(
                        jointLandlordName = "Bob",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        lettingAgentEmail = "agent@example.com",
                        propertyRecordUrl = "https://example.com/property",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/CancelDelegationJointLandlordNotification.md",
                ),
                EmailTemplateTestData(
                    CancelDelegationLettingAgentNotificationEmail(
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                    ),
                    "/emails/CancelDelegationLettingAgentNotification.md",
                ),
                EmailTemplateTestData(
                    DelegateToLettingAgentConfirmationEmail(
                        recipientName = "James",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        prn = "P-XXXX-XXXX",
                        lettingAgentEmail = "agent-1@example.com",
                        propertyRecordUrl = "https://example.com/property/1",
                    ),
                    "/emails/DelegateToLettingAgentConfirmation.md",
                ),
                EmailTemplateTestData(
                    JointLandlordDelegateToLettingAgentNotificationEmail(
                        recipientName = "James",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        lettingAgentEmail = "agent-1@example.com",
                        propertyRecordUrl = "https://example.com/property/1",
                        prn = "P-XXXX-XXXX",
                    ),
                    "/emails/JointLandlordDelegateToLettingAgentNotification.md",
                ),
                EmailTemplateTestData(
                    PropertyUpdateWithLettingAgentRemovedConfirmation(
                        recipientName = "James",
                        singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        prn = "P-XXXX-YYYY",
                        updater = PropertyUpdater.YOU,
                        updatedBullets = listOf("The property was made unoccupied"),
                        lettingAgentEmail = "agent@example.com",
                        propertyRecordUrl = "https://example.com/property/1",
                    ),
                    "/emails/PropertyUpdateWithLettingAgentRemovedConfirmation.md",
                ),
                EmailTemplateTestData(
                    DelegateToLettingAgentInvitationEmail(
                        propertyAddress = "11 Street\nTown\nPostcode",
                        registrationNumber = "P-CCCC-CCCC",
                        invitationLink = "https://example.com/start/abc123",
                        singleLineAddress = "11 Street, Town, Postcode",
                    ),
                    "/emails/DelegateToLettingAgentInvitation.md",
                ),
                EmailTemplateTestData(
                    DelegateToLettingAgentInvitationWithDeadlineEmail(
                        propertyAddress = "11 Street\nTown\nPostcode",
                        registrationNumber = "P-CCCC-CCCC",
                        invitationLink = "https://example.com/start/abc123",
                        deadlineDate = "13 June 2026",
                        singleLineAddress = "11 Street, Town, Postcode",
                    ),
                    "/emails/DelegateToLettingAgentInvitationWithDeadline.md",
                ),
                EmailTemplateTestData(
                    LettingAgentComplianceUpdateNotificationEmail(
                        recipientName = "James Smithson",
                        multiLineAddress = "Flat 1\n11 Elm Street\nLondon\nNE1 2EB",
                        registrationNumber = "P-XXXX-YYYY",
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = "1 November 2026",
                        propertyRecordUrl = "https://example.com/property/1",
                    ),
                    "/emails/LettingAgentComplianceUpdateNotification.md",
                ),
                EmailTemplateTestData(
                    LettingAgentPropertyDeactivatedNotificationEmail(
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                        singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                    ),
                    "/emails/LettingAgentPropertyDeactivatedNotification.md",
                ),
                EmailTemplateTestData(
                    LettingAgentVirusScanUnsuccessfulEmail(
                        certificateType = "Gas safety certificate",
                        propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                    ),
                    "/emails/LettingAgentVirusScanUnsuccessful.md",
                ),
                EmailTemplateTestData(
                    PropertyDeactivationInviteeCancellationEmail(
                        multiLineAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                    ),
                    "/emails/PropertyDeactivationInviteeCancellation.md",
                ),
                EmailTemplateTestData(
                    ChangeOrgTeamMemberAccessLevelEmail(
                        memberName = "Anita Locke",
                        roleName = "administrator",
                        organisationName = "Test Organisation Name",
                        isAdmin = true,
                        dashboardUrl = URI("dashboardUrl"),
                    ),
                    "/emails/ChangeOrgTeamMemberAccessLevel.md",
                    allowExtraKeys = true,
                ),
                EmailTemplateTestData(
                    RemoveOrgTeamMemberConfirmationEmail(
                        adminName = "Alex Admin",
                        memberName = "Anita Locke",
                        organisationName = "Keystone Living Group",
                        teamMembersUrl = URI("teamMembersUrl"),
                    ),
                    "/emails/RemoveOrgTeamMemberConfirmation.md",
                ),
                EmailTemplateTestData(
                    PaymentRequiresManualInterventionEmail(
                        paymentId = "payment-id",
                        paymentReference = "payment-reference",
                        amountInPence = 2000,
                        paymentCreatedAt = Instant.parse("2026-01-01T12:00:00Z"),
                        reason = "reason",
                    ),
                    "/emails/PaymentRequiresManualIntervention.md",
                ),
                EmailTemplateTestData(
                    RemoveOrgTeamMemberNotificationEmail(
                        memberName = "Anita Locke",
                        organisationName = "Keystone Living Group",
                    ),
                    "/emails/RemoveOrgTeamMemberNotification.md",
                ),
                EmailTemplateTestData(
                    FreeholderAddedToPropertyEmail(
                        freeholderName = "Sarah Thompson",
                        freeholderEmail = "sarah@example.com",
                        propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                        landlords = listOf("Jamie Jameson (jamie@example.com)"),
                        gdsStartPageUrl = "https://example.test/gds-start-page",
                        privacyNoticeUrl = "https://example.test/landlord/privacy-notice",
                    ),
                    "/emails/FreeholderAddedToPropertyEmail.md",
                ),
                EmailTemplateTestData(
                    SuperiorLandlordAddedToPropertyEmail(
                        superiorLandlordName = "James Smith",
                        superiorLandlordEmail = "james.smith@example.com",
                        propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                        landlords = listOf("Jamie Jameson (jamie.jameson@example.com)"),
                        gdsStartPageUrl = "https://example.test/gds-start-page",
                        privacyNoticeUrl = "https://example.test/landlord/privacy-notice",
                    ),
                    "/emails/SuperiorLandlordAddedToPropertyEmail.md",
                ),
                EmailTemplateTestData(
                    PassphraseEmail("time anything costume"),
                    "/emails/Passphrase.md",
                ),
            )
    }

    data class EmailTemplateTestData(
        val model: EmailTemplateModel,
        val markdownLocation: String,
        val allowExtraKeys: Boolean = false,
    ) {
        override fun toString(): String = model.javaClass.simpleName
    }

    @ParameterizedTest(name = "{0} keys match markdown")
    @MethodSource("templateList")
    fun `EmailTemplateModels hashmaps have keys that match the parameters in their markdown templates`(testData: EmailTemplateTestData) {
        // Arrange
        val emailTemplateMetadata = NotifyTemplateMetadataFactory(null, "/emails/emailTemplates.json")
        val storedBody = javaClass.getResource(testData.markdownLocation)?.readText() ?: ""
        val storedMetadata =
            emailTemplateMetadata.metadataList.single { metadata ->
                metadata.enumName == testData.model.template.name
            }

        val subjectParameters = storedMetadata.subject?.let(::extractParameters).orEmpty()
        val bodyParameters = extractParameters(storedBody)
        val parameters = (subjectParameters + bodyParameters).distinct()

        // Act
        val modelHashMap = testData.model.toHashMap()

        // Assert
        if (!testData.allowExtraKeys) {
            Assertions.assertEquals(parameters.size, modelHashMap.size)
        }

        for (parameter in parameters) {
            if (isOptionalContentParameter(parameter)) {
                modelHashMap[extractOptionalContentParameter(parameter)] in listOf("yes", "no")
            } else {
                modelHashMap.keys.single { key -> key == parameter }
            }
        }
    }

    @ParameterizedTest
    @CsvSource("true,yes", "false,no")
    fun `joint landlord invitation accepted email includes whether the landlord was reactivated as yes or no personalisation`(
        landlordReactivated: Boolean,
        expectedPersonalisation: String,
    ) {
        // Arrange
        val email =
            JointLandlordInvitationAcceptedEmail(
                recipientName = "Jill",
                propertyAddress = "Flat 1\n11 Elm Drive\nLondon\nNW2 2DK",
                propertyRecordUrl = "https://example.com/property",
                propertyRegistrationNumber = "P-GD47-39FX",
                landlordReactivated = landlordReactivated,
            )

        // Act
        val hashMap = email.toHashMap()

        // Assert
        Assertions.assertEquals(expectedPersonalisation, hashMap["landlordReactivated"])
    }

    // TODO PDJB-2468: Remove this test when the EMAILS_INTERNAL_AUDIT flag is removed
    @ParameterizedTest
    @CsvSource("YOU,no", "JOINT_LANDLORD,no", "LETTING_AGENT,yes")
    fun `property update email says whether the updater is a letting agent`(
        updater: PropertyUpdater,
        expectedPersonalisation: String,
    ) {
        // Arrange
        val email =
            PropertyUpdateConfirmationBefore2465(
                recipientName = "Lois",
                singleLineAddress = "Flat 1, 11 Elm Street, London, NW1 1AA",
                propertyAddress = "Flat 1\n11 Elm Street\nLondon\nNW1 1AA",
                prn = "P-XXXX-YYYY",
                updater = updater,
                updatedBullets = listOf("The ownership type"),
                propertyRecordUrl = "https://example.com/property/1",
            )

        // Act
        val hashMap = email.toHashMap()

        // Assert
        Assertions.assertEquals(updater.text, hashMap["updater"])
        Assertions.assertEquals(expectedPersonalisation, hashMap["updater is letting agent"])
    }

    @ParameterizedTest
    @CsvSource(
        "true, false, true, yes",
        "false, false, true, no",
        "true, true, true, no",
        "true, false, false, no",
    )
    fun `property registration email shows missing details only when occupied not delegated and details are missing`(
        isOccupied: Boolean,
        isDelegatedToLettingAgent: Boolean,
        licenseProvideLater: Boolean,
        expectedHasMissingDetails: String,
    ) {
        // Arrange
        val email =
            createPropertyRegistrationConfirmationEmail(
                isOccupied = isOccupied,
                isDelegatedToLettingAgent = isDelegatedToLettingAgent,
                licenseProvideLater = licenseProvideLater,
            )

        // Act
        val hashMap = email.toHashMap()

        // Assert
        Assertions.assertEquals(expectedHasMissingDetails, hashMap["hasMissingDetails"])
        if (expectedHasMissingDetails == "yes") {
            Assertions.assertTrue(hashMap["missingDetailsList"].orEmpty().contains("licensing details"))
        } else {
            Assertions.assertEquals("", hashMap["missingDetailsList"])
        }
    }

    @ParameterizedTest
    @CsvSource("true,yes", "false,no")
    fun `property registration email includes whether the landlord was reactivated as yes or no personalisation`(
        landlordReactivated: Boolean,
        expectedPersonalisation: String,
    ) {
        // Arrange
        val email =
            createPropertyRegistrationConfirmationEmail(
                landlordReactivated = landlordReactivated,
            )

        // Act
        val hashMap = email.toHashMap()

        // Assert
        Assertions.assertEquals(expectedPersonalisation, hashMap["landlordReactivated"])
    }

    @Test
    fun `property registration email maps the recipient, address, registration number, property url and footer`() {
        val hashMap = createPropertyRegistrationConfirmationEmail().toHashMap()

        Assertions.assertEquals("Alice Smith", hashMap["recipient name"])
        Assertions.assertEquals("1 Street Name, AB1 2CD", hashMap["single line address"])
        Assertions.assertEquals("1 Street Name\nAB1 2CD", hashMap["property address"])
        Assertions.assertEquals("P-XXX-YYY", hashMap["prn"])
        Assertions.assertEquals("https://example.com/landlord/property-details/1", hashMap["property url"])
        Assertions.assertEquals(GET_HELP_EMAIL_FOOTER, hashMap["footer"])
    }

    @ParameterizedTest
    @CsvSource(
        "false, false, false, no",
        "true, false, false, yes",
        "false, true, false, yes",
        "false, false, true, yes",
    )
    fun `property registration email has remaining actions when any steps left section is shown`(
        licenseProvideLater: Boolean,
        isDelegatedToLettingAgent: Boolean,
        hasJointLandlords: Boolean,
        expectedHasRemainingActions: String,
    ) {
        val email =
            createPropertyRegistrationConfirmationEmail(
                licenseProvideLater = licenseProvideLater,
                isDelegatedToLettingAgent = isDelegatedToLettingAgent,
                jointLandlordEmails = if (hasJointLandlords) listOf("joint@example.com") else null,
            )

        Assertions.assertEquals(expectedHasRemainingActions, email.toHashMap()["hasRemainingActions"])
    }

    @Test
    fun `property registration email includes the missing details deadline text only when missing details are shown`() {
        val withMissingDetails = createPropertyRegistrationConfirmationEmail(licenseProvideLater = true).toHashMap()
        val withoutMissingDetails = createPropertyRegistrationConfirmationEmail().toHashMap()

        Assertions.assertEquals("^ Add these details before 2 January 2027.", withMissingDetails["missingDetailsDeadlineText"])
        Assertions.assertEquals("", withoutMissingDetails["missingDetailsDeadlineText"])
    }

    @Test
    fun `property registration email includes the letting agent deadline text only when delegated to a letting agent`() {
        val delegated = createPropertyRegistrationConfirmationEmail(isDelegatedToLettingAgent = true).toHashMap()
        val notDelegated = createPropertyRegistrationConfirmationEmail().toHashMap()

        Assertions.assertEquals(
            "^ These details must be provided by 2 January 2027. We’ll notify you by email when any of this information is added.",
            delegated["lettingAgentDeadlineText"],
        )
        Assertions.assertEquals("", notDelegated["lettingAgentDeadlineText"])
    }

    @Test
    fun `property registration email hides the letting agent section when an unoccupied property is delegated`() {
        val hashMap =
            createPropertyRegistrationConfirmationEmail(isOccupied = false, isDelegatedToLettingAgent = true)
                .copy(provideLaterDeadline = null)
                .toHashMap()

        Assertions.assertEquals("no", hashMap["hasRemainingActions"])
        Assertions.assertEquals("no", hashMap["hasDelegatedToLettingAgent"])
        Assertions.assertEquals("", hashMap["lettingAgentProvideList"])
        Assertions.assertEquals("", hashMap["lettingAgentDeadlineText"])
    }

    @ParameterizedTest
    @CsvSource("true,yes", "false,no")
    fun `organisation registration email includes the feature flag as yes or no personalisation`(
        isMultiUserOrganisationsEnabled: Boolean,
        expectedPersonalisation: String,
    ) {
        val email =
            OrganisationalLandlordRegistrationConfirmationEmail(
                registrantName = "Jill Jones",
                organisationName = "Test Organisation Name",
                lrn = "L-CCCC-CCCC",
                prsdURL = "prsdUrl",
                isMultiUserOrganisationsEnabled = isMultiUserOrganisationsEnabled,
            )

        Assertions.assertEquals(
            hashMapOf(
                "registrant name" to "Jill Jones",
                "organisation name" to "Test Organisation Name",
                "LRN" to "L-CCCC-CCCC",
                "PRSD URL" to "prsdUrl",
                "isMultiUserOrganisationsEnabled" to expectedPersonalisation,
                "footer" to GET_HELP_EMAIL_FOOTER,
            ),
            email.toHashMap(),
        )
    }

    @Test
    fun `property registration email uses the template with payment information and formats the payment details when they are given`() {
        val email =
            createPropertyRegistrationConfirmationEmail(
                paymentDetails =
                    PropertyRegistrationConfirmationEmail.PaymentDetails(
                        amountInPence = 2550,
                        paymentDate = LocalDate.of(2026, 10, 5),
                        renewalDate = LocalDate.of(2027, 3, 31),
                    ),
            )

        val hashMap = email.toHashMap()

        Assertions.assertEquals(EmailTemplate.PROPERTY_REGISTRATION_CONFIRMATION_WITH_PAYMENT, email.template)
        Assertions.assertEquals("£25.50", hashMap["payment amount"])
        Assertions.assertEquals("5 October 2026", hashMap["payment date"])
        Assertions.assertEquals("31 March 2027", hashMap["renewal date"])
    }

    // TODO PDJB-1734: Remove this test when the PAYMENTS flag is removed
    @Test
    fun `property registration email uses the template without payment information when payments is disabled`() {
        val email = createPropertyRegistrationConfirmationEmail()

        val hashMap = email.toHashMap()

        Assertions.assertEquals(EmailTemplate.PROPERTY_REGISTRATION_CONFIRMATION, email.template)
        Assertions.assertFalse(hashMap.keys.any { it in listOf("payment amount", "payment date", "renewal date") })
    }

    @ParameterizedTest
    @CsvSource("true,yes", "false,no")
    fun `property reactivation email includes whether the landlord was reactivated as yes or no personalisation`(
        landlordReactivated: Boolean,
        expectedPersonalisation: String,
    ) {
        val email = createPropertyReactivationConfirmationEmail(landlordReactivated = landlordReactivated)

        Assertions.assertEquals(expectedPersonalisation, email.toHashMap()["landlordReactivated"])
    }

    @ParameterizedTest
    @CsvSource("true,yes", "false,no")
    fun `property reactivation email includes whether the property has joint landlords as yes or no personalisation`(
        hasJointLandlords: Boolean,
        expectedPersonalisation: String,
    ) {
        val email = createPropertyReactivationConfirmationEmail(hasJointLandlords = hasJointLandlords)

        Assertions.assertEquals(expectedPersonalisation, email.toHashMap()["hasJointLandlords"])
    }

    @Test
    fun `property reactivation email uses the template with payment information and formats the payment details when they are given`() {
        val email =
            createPropertyReactivationConfirmationEmail(
                paymentDetails =
                    PropertyRegistrationConfirmationEmail.PaymentDetails(
                        amountInPence = 2550,
                        paymentDate = LocalDate.of(2026, 10, 5),
                        renewalDate = LocalDate.of(2027, 3, 31),
                    ),
            )

        val hashMap = email.toHashMap()

        Assertions.assertEquals(EmailTemplate.PROPERTY_REACTIVATION_CONFIRMATION_WITH_PAYMENT, email.template)
        Assertions.assertEquals("£25.50", hashMap["payment amount"])
        Assertions.assertEquals("5 October 2026", hashMap["payment date"])
        Assertions.assertEquals("31 March 2027", hashMap["renewal date"])
    }

    @Test
    fun `property reactivation email uses the template without payment information when no payment details are given`() {
        val email = createPropertyReactivationConfirmationEmail()

        val hashMap = email.toHashMap()

        Assertions.assertEquals(EmailTemplate.PROPERTY_REACTIVATION_CONFIRMATION, email.template)
        Assertions.assertFalse(hashMap.keys.any { it in listOf("payment amount", "payment date", "renewal date") })
    }

    @Test
    fun `landlord registration email uses the template with the scheduled deactivation date and formats it when it is given`() {
        val email =
            LandlordRegistrationConfirmationEmail(
                "Jane Smith",
                "L-CCCC-CCCC",
                "prsdUrl",
                scheduledDeactivationDate = LocalDate.of(2027, 2, 7),
            )

        Assertions.assertEquals(EmailTemplate.LANDLORD_REGISTRATION_CONFIRMATION_EMAIL, email.template)
        Assertions.assertEquals("7 February 2027", email.toHashMap()["deactivation date"])
    }

    // TODO PDJB-2149: Remove this test when the ACTIVE_INACTIVE flag is removed
    @Test
    fun `landlord registration email uses the template without the scheduled deactivation date when it is not given`() {
        val email = LandlordRegistrationConfirmationEmail("Jane Smith", "L-CCCC-CCCC", "prsdUrl")

        Assertions.assertEquals(EmailTemplate.LANDLORD_REGISTRATION_CONFIRMATION_EMAIL_BEFORE_844, email.template)
        Assertions.assertFalse(email.toHashMap().containsKey("deactivation date"))
    }

    @Test
    fun `organisation registration email uses the template with the scheduled deactivation date and formats it when it is given`() {
        val email =
            OrganisationalLandlordRegistrationConfirmationEmail(
                registrantName = "Jill Jones",
                organisationName = "Test Organisation Name",
                lrn = "L-CCCC-CCCC",
                prsdURL = "prsdUrl",
                scheduledDeactivationDate = LocalDate.of(2027, 2, 7),
            )

        Assertions.assertEquals(EmailTemplate.ORGANISATIONAL_LANDLORD_REGISTRATION_CONFIRMATION_EMAIL, email.template)
        Assertions.assertEquals("7 February 2027", email.toHashMap()["deactivation date"])
    }

    // TODO PDJB-2149: Remove this test when the ACTIVE_INACTIVE flag is removed
    @Test
    fun `organisation registration email uses the template without the scheduled deactivation date when it is not given`() {
        val email =
            OrganisationalLandlordRegistrationConfirmationEmail(
                registrantName = "Jill Jones",
                organisationName = "Test Organisation Name",
                lrn = "L-CCCC-CCCC",
                prsdURL = "prsdUrl",
            )

        Assertions.assertEquals(EmailTemplate.ORGANISATIONAL_LANDLORD_REGISTRATION_CONFIRMATION_EMAIL_BEFORE_844, email.template)
        Assertions.assertFalse(email.toHashMap().containsKey("deactivation date"))
    }

    @Test
    fun `individual landlord update email shows the updated detail as a single item bullet list`() {
        val email = IndividualLandlordUpdateConfirmation("Jane Smith", "L-XXXX-XXXX", URI("dashboardUrl"), "email address")

        Assertions.assertEquals("* email address", email.toHashMap()["updated detail"])
    }

    @Test
    fun `organisational landlord update email shows the updated detail as a single item bullet list`() {
        val email =
            OrganisationalLandlordUpdateConfirmation(
                "Jane Smith",
                "Organisation name",
                "L-XXXX-XXXX",
                URI("dashboardUrl"),
                "organisation name",
            )

        Assertions.assertEquals("* organisation name", email.toHashMap()["updated detail"])
    }

    private fun createPropertyReactivationConfirmationEmail(
        hasJointLandlords: Boolean = false,
        landlordReactivated: Boolean = false,
        paymentDetails: PropertyRegistrationConfirmationEmail.PaymentDetails? = null,
    ) = PropertyReactivationConfirmationEmail(
        recipientName = "Alice Smith",
        multiLineAddress = "Flat 1\n11 Elm Drive\nLondon\nNW8 2DK",
        registrationNumber = "P-XXXX-YYYY",
        dashboardUrl = "https://example.com/landlord/dashboard",
        hasJointLandlords = hasJointLandlords,
        landlordReactivated = landlordReactivated,
        paymentDetails = paymentDetails,
    )

    private fun isOptionalContentParameter(parameter: String): Boolean = extractOptionalContentParameter(parameter).isNotEmpty()

    private fun extractOptionalContentParameter(parameter: String): String = parameter.substringBefore("??", "")

    private fun extractParameters(body: String): List<String> {
        val parameterRegex = Regex("\\(\\((.*?)\\)\\)")
        return parameterRegex.findAll(body).map { result -> result.value.trim(')').trim('(') }.toList()
    }
}
