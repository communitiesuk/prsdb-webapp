package uk.gov.communities.prsdb.webapp.models.dataModels

import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.communities.prsdb.webapp.constants.PROVIDE_LATER_DEADLINE_DAYS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.ComplianceCertStatus
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.exceptions.UnexpectedElectricalCertTypeException
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.testHelpers.builders.PropertyComplianceBuilder
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPropertyComplianceData.Companion.createComplianceStatus
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ComplianceStatusDataModelTests {
    @ParameterizedTest(name = "shouldShowCert returns {2} for status {0} when isOccupied is {1}")
    @MethodSource("provideShouldShowCertCases")
    fun `shouldShowCert returns expected value based on occupancy and cert status`(
        status: ComplianceCertStatus,
        isOccupied: Boolean,
        expectedResult: Boolean,
    ) {
        val dataModel =
            ComplianceStatusDataModel(
                propertyOwnershipId = 1L,
                singleLineAddress = "123 Example St",
                registrationNumber = "P-XXXX-XXXX",
                gasSafetyStatus = status,
                electricalSafetyStatus = ComplianceCertStatus.ADDED,
                epcStatus = ComplianceCertStatus.ADDED,
                isComplete = true,
                isOccupied = isOccupied,
            )

        assertEquals(expectedResult, dataModel.shouldShowCert(status))
    }

    @Test
    fun `shouldShowOnComplianceActionsPage returns true for vacant property with expired cert`() {
        val dataModel =
            ComplianceStatusDataModel(
                propertyOwnershipId = 1L,
                singleLineAddress = "123 Example St",
                registrationNumber = "P-XXXX-XXXX",
                gasSafetyStatus = ComplianceCertStatus.EXPIRED,
                electricalSafetyStatus = ComplianceCertStatus.HAS_FAULTS,
                epcStatus = ComplianceCertStatus.ADDED,
                isComplete = true,
                isOccupied = false,
            )
        assertTrue(dataModel.shouldShowOnComplianceActionsPage)
    }

    @Test
    fun `shouldShowOnComplianceActionsPage returns false for vacant property with only non-added certs`() {
        val dataModel =
            ComplianceStatusDataModel(
                propertyOwnershipId = 1L,
                singleLineAddress = "123 Example St",
                registrationNumber = "P-XXXX-XXXX",
                gasSafetyStatus = ComplianceCertStatus.HAS_FAULTS,
                electricalSafetyStatus = ComplianceCertStatus.HAS_FAULTS,
                epcStatus = ComplianceCertStatus.HAS_FAULTS,
                isComplete = true,
                isOccupied = false,
            )
        assertFalse(dataModel.shouldShowOnComplianceActionsPage)
    }

    @Test
    fun `shouldShowOnComplianceActionsPage returns true for occupied property with non-added certs`() {
        val dataModel =
            ComplianceStatusDataModel(
                propertyOwnershipId = 1L,
                singleLineAddress = "123 Example St",
                registrationNumber = "P-XXXX-XXXX",
                gasSafetyStatus = ComplianceCertStatus.HAS_FAULTS,
                electricalSafetyStatus = ComplianceCertStatus.HAS_FAULTS,
                epcStatus = ComplianceCertStatus.HAS_FAULTS,
                isComplete = true,
                isOccupied = true,
            )
        assertTrue(dataModel.shouldShowOnComplianceActionsPage)
    }

    @Test
    fun `shouldShowOnComplianceActionsPage returns false when all certs are ADDED`() {
        val dataModel =
            ComplianceStatusDataModel(
                propertyOwnershipId = 1L,
                singleLineAddress = "123 Example St",
                registrationNumber = "P-XXXX-XXXX",
                gasSafetyStatus = ComplianceCertStatus.ADDED,
                electricalSafetyStatus = ComplianceCertStatus.ADDED,
                epcStatus = ComplianceCertStatus.ADDED,
                isComplete = true,
                isOccupied = true,
            )
        assertFalse(dataModel.shouldShowOnComplianceActionsPage)
    }

    @Test
    fun `fromPropertyCompliance returns a ComplianceStatusDataModel with correct non-status values`() {
        // Arrange
        val propertyCompliance = PropertyComplianceBuilder.createWithInDateCerts()
        val propertyOwnershipRegNum =
            RegistrationNumberDataModel
                .fromRegistrationNumber(propertyCompliance.propertyOwnership.registrationNumber)
                .toString()

        // Act
        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        // Assert
        assertEquals(propertyCompliance.propertyOwnership.id, complianceStatusDataModel.propertyOwnershipId)
        assertEquals(propertyCompliance.propertyOwnership.address.singleLineAddress, complianceStatusDataModel.singleLineAddress)
        assertEquals(propertyOwnershipRegNum, complianceStatusDataModel.registrationNumber)
        assertTrue(complianceStatusDataModel.isComplete)
        assertEquals(propertyCompliance.propertyOwnership.isOccupied, complianceStatusDataModel.isOccupied)
    }

    @Test
    fun `fromPropertyCompliance sets provideLaterDeadline from the property ownership when occupied since registration`() {
        // Arrange
        val registrationInstant = LocalDate.of(2025, 3, 1).atStartOfDay(DateTimeHelper.UK_ZONE).toInstant()
        val propertyOwnership = MockLandlordData.createOccupiedPropertyOwnership(createdDate = registrationInstant)
        val propertyCompliance = PropertyComplianceBuilder().withPropertyOwnership(propertyOwnership).build()

        // Act
        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        // Assert
        assertEquals(
            registrationInstant.atZone(DateTimeHelper.UK_ZONE).toLocalDate().plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong()),
            complianceStatusDataModel.provideLaterDeadline,
        )
    }

    @Test
    fun `fromPropertyCompliance leaves provideLaterDeadline null when the property was occupied after registration`() {
        // Arrange
        val propertyOwnership = MockLandlordData.createOccupiedPropertyOwnership(hasOccupancyBeenUpdated = true)
        val propertyCompliance = PropertyComplianceBuilder().withPropertyOwnership(propertyOwnership).build()

        // Act
        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        // Assert
        assertNull(complianceStatusDataModel.provideLaterDeadline)
    }

    @ParameterizedTest(name = "when {0}")
    @MethodSource("provideGasSafetyStatuses")
    fun `fromPropertyCompliance returns the correct gas safety status`(
        propertyCompliance: PropertyCompliance,
        expectedStatus: ComplianceCertStatus,
    ) {
        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)
        assertEquals(expectedStatus, complianceStatusDataModel.gasSafetyStatus)
    }

    @ParameterizedTest(name = "when {0}")
    @MethodSource("provideElectricalAndEpcStatuses")
    fun `fromPropertyCompliance returns the correct electrical and EPC statuses`(
        propertyCompliance: PropertyCompliance,
        expectedStatus: ComplianceCertStatus,
    ) {
        // Act
        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        // Assert
        assertEquals(expectedStatus, complianceStatusDataModel.electricalSafetyStatus)
        assertEquals(expectedStatus, complianceStatusDataModel.epcStatus)
    }

    @Test
    fun `fromPropertyCompliance rejects a stored expiry date without a cert type`() {
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withOccupiedPropertyOwnership()
                .withElectricalSafety(certType = null)
                .build()

        assertThrows<UnexpectedElectricalCertTypeException> { createComplianceStatus(propertyCompliance) }
    }

    @Test
    fun `fromPropertyCompliance uses the EIC expiry date derived from the issue date`() {
        val expiryDate = LocalDate.of(2000, 6, 1)
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withOccupiedPropertyOwnership()
                .withElectricalSafety(expiryDate = expiryDate, certType = CertificateType.Eic)
                .build()

        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        assertEquals(expiryDate, complianceStatusDataModel.electricalSafetyExpiryDate)
        assertEquals(ComplianceCertStatus.EXPIRED, complianceStatusDataModel.electricalSafetyStatus)
    }

    @Test
    fun `fromPropertyCompliance preserves EICR expiry`() {
        val expiryDate = LocalDate.now(DateTimeHelper.UK_ZONE).plusDays(1)
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withOccupiedPropertyOwnership()
                .withElectricalSafety(expiryDate = expiryDate, certType = CertificateType.Eicr)
                .build()

        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        assertEquals(expiryDate, complianceStatusDataModel.electricalSafetyExpiryDate)
    }

    @Test
    fun `fromPropertyCompliance includes the stored EIC issue date`() {
        val issueDate = LocalDate.of(2025, 6, 1)
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withOccupiedPropertyOwnership()
                .withEicIssueDate(issueDate)
                .build()

        val complianceStatusDataModel = createComplianceStatus(propertyCompliance)

        assertEquals(issueDate, complianceStatusDataModel.eicIssueDate)
    }

    companion object {
        @JvmStatic
        private fun provideShouldShowCertCases() =
            listOf(
                // EXPIRED always shows
                arguments(ComplianceCertStatus.EXPIRED, true, true),
                arguments(ComplianceCertStatus.EXPIRED, false, true),
                // HAS_FAULTS only shows when occupied
                arguments(ComplianceCertStatus.HAS_FAULTS, true, true),
                arguments(ComplianceCertStatus.HAS_FAULTS, false, false),
                // ADDED never shows
                arguments(ComplianceCertStatus.ADDED, true, false),
                arguments(ComplianceCertStatus.ADDED, false, false),
                // NOT_REQUIRED never shows
                arguments(ComplianceCertStatus.NOT_REQUIRED, true, false),
                arguments(ComplianceCertStatus.NOT_REQUIRED, false, false),
            )

        @JvmStatic
        private fun provideGasSafetyStatuses() =
            listOf(
                arguments(
                    named(
                        "the property has no gas supply",
                        PropertyComplianceBuilder().withOccupiedPropertyOwnership().withHasGasSupply(false).build(),
                    ),
                    ComplianceCertStatus.NOT_REQUIRED,
                ),
                arguments(
                    named(
                        "gas supply status is unknown and gas details will be provided later",
                        PropertyComplianceBuilder()
                            .withOccupiedPropertyOwnership()
                            .withGasSafetyCertProvideLater()
                            .build(),
                    ),
                    ComplianceCertStatus.PROVIDE_LATER,
                ),
                arguments(
                    named(
                        "gas supply status is unknown and the provide-later flag has been cleared",
                        PropertyComplianceBuilder().withOccupiedPropertyOwnership().build(),
                    ),
                    ComplianceCertStatus.HAS_FAULTS,
                ),
                arguments(
                    named(
                        "the property has a gas supply without a certificate",
                        PropertyComplianceBuilder().withOccupiedPropertyOwnership().withHasGasSupply().build(),
                    ),
                    ComplianceCertStatus.HAS_FAULTS,
                ),
                arguments(
                    named(
                        "a gas certificate has expired",
                        PropertyComplianceBuilder()
                            .withOccupiedPropertyOwnership()
                            .withHasGasSupply()
                            .withExpiredGasSafetyCert()
                            .build(),
                    ),
                    ComplianceCertStatus.EXPIRED,
                ),
                arguments(
                    named(
                        "an in-date gas certificate has been added",
                        PropertyComplianceBuilder()
                            .withOccupiedPropertyOwnership()
                            .withHasGasSupply()
                            .withGasSafetyCert()
                            .build(),
                    ),
                    ComplianceCertStatus.ADDED,
                ),
            )

        @JvmStatic
        private fun provideElectricalAndEpcStatuses() =
            listOf(
                arguments(
                    named("when in-date certs have been added", PropertyComplianceBuilder.createWithInDateCerts()),
                    ComplianceCertStatus.ADDED,
                ),
                arguments(
                    named("when exemptions have been added", PropertyComplianceBuilder.createWithCertExemptions()),
                    ComplianceCertStatus.ADDED,
                ),
                arguments(
                    named("when certs are missing", PropertyComplianceBuilder.createWithMissingCerts(true)),
                    ComplianceCertStatus.HAS_FAULTS,
                ),
                arguments(
                    named(
                        "when electrical is missing and epc has a low energy rating",
                        PropertyComplianceBuilder.createWithGasElectricMissingAndEpcLowEnergy(true),
                    ),
                    ComplianceCertStatus.HAS_FAULTS,
                ),
                arguments(
                    named("when certs are expired", PropertyComplianceBuilder.createWithExpiredCerts()),
                    ComplianceCertStatus.EXPIRED,
                ),
                arguments(
                    named(
                        "when certs are expired and epc has a low energy rating",
                        PropertyComplianceBuilder.createWithExpiredCertsAndLowEpcRating(),
                    ),
                    ComplianceCertStatus.EXPIRED,
                ),
            )
    }
}
