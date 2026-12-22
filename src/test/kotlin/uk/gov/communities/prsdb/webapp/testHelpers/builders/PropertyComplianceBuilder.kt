package uk.gov.communities.prsdb.webapp.testHelpers.builders

import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.constants.GAS_SAFETY_CERT_VALIDITY_MONTHS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.EpcExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.constants.enums.MeesExemptionReason
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.LocalDate

class PropertyComplianceBuilder {
    private val propertyCompliance = PropertyCompliance()

    fun build() = propertyCompliance

    fun withPropertyOwnership(
        propertyOwnership: PropertyOwnership = MockLandlordData.createPropertyOwnership(),
    ): PropertyComplianceBuilder {
        ReflectionTestUtils.setField(propertyCompliance, "propertyOwnership", propertyOwnership)
        return this
    }

    fun withOccupiedPropertyOwnership(): PropertyComplianceBuilder {
        ReflectionTestUtils.setField(propertyCompliance, "propertyOwnership", MockLandlordData.createOccupiedPropertyOwnership())
        return this
    }

    fun withUnoccupiedPropertyOwnership(): PropertyComplianceBuilder {
        ReflectionTestUtils.setField(propertyCompliance, "propertyOwnership", MockLandlordData.createUnoccupiedPropertyOwnership())
        return this
    }

    fun withPropertyOwnershipWithOccupancy(isOccupied: Boolean) =
        when (isOccupied) {
            true -> withOccupiedPropertyOwnership()
            false -> withUnoccupiedPropertyOwnership()
        }

    fun withHasGasSupply(hasGasSupply: Boolean = true): PropertyComplianceBuilder {
        propertyCompliance.hasGasSupply = hasGasSupply
        return this
    }

    fun withGasSafetyCertProvideLater(provideLater: Boolean = true): PropertyComplianceBuilder {
        propertyCompliance.gasSafetyCertProvideLater = provideLater
        return this
    }

    fun withGasSafetyCert(
        issueDate: LocalDate = LocalDate.now(),
        fileUpload: FileUpload? =
            FileUpload(
                FileUploadStatus.SCANNED,
                "property_1_gas_safety_certificate",
                "pdf",
                "etag",
                "versionId",
            ),
    ): PropertyComplianceBuilder {
        propertyCompliance.gasSafetyFileUploads = fileUpload?.let { mutableListOf(it) } ?: mutableListOf()
        propertyCompliance.gasSafetyCertIssueDate = issueDate
        return this
    }

    fun withGasSafetyFileUploads(
        fileUploads: List<FileUpload> =
            listOf(
                FileUpload(
                    FileUploadStatus.SCANNED,
                    "property_1_gas_safety_certificate",
                    "pdf",
                    "etag",
                    "versionId",
                ),
            ),
    ): PropertyComplianceBuilder {
        propertyCompliance.gasSafetyFileUploads = fileUploads.toMutableList()
        return this
    }

    fun withExpiredGasSafetyCert(): PropertyComplianceBuilder {
        propertyCompliance.gasSafetyCertIssueDate = LocalDate.now().minusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()).minusDays(1)
        return this
    }

    // Combined convenience methods for Electrical Safety
    fun withEicr(
        expiryDate: LocalDate = LocalDate.now().plusYears(5),
        fileUpload: FileUpload =
            FileUpload(
                FileUploadStatus.SCANNED,
                "property_1_eicr.pdf",
                "pdf",
                "etag",
                "versionId",
            ),
    ): PropertyComplianceBuilder {
        propertyCompliance.electricalSafetyFileUploads = mutableListOf(fileUpload)
        return withEicrExpiryDate(expiryDate)
    }

    fun withEic(
        issueDate: LocalDate = LocalDate.now(),
        fileUpload: FileUpload =
            FileUpload(
                FileUploadStatus.SCANNED,
                "property_1_eic.pdf",
                "pdf",
                "etag",
                "versionId",
            ),
    ): PropertyComplianceBuilder {
        propertyCompliance.electricalSafetyFileUploads = mutableListOf(fileUpload)
        return withEicIssueDate(issueDate)
    }

    fun withElectricalSafetyFileUploads(
        fileUploads: List<FileUpload> =
            listOf(
                FileUpload(
                    FileUploadStatus.SCANNED,
                    "property_1_eicr",
                    "pdf",
                    "etag",
                    "versionId",
                ),
            ),
    ): PropertyComplianceBuilder {
        propertyCompliance.electricalSafetyFileUploads = fileUploads.toMutableList()
        return this
    }

    fun withEicrExpiryDate(expiryDate: LocalDate = LocalDate.now().plusYears(5)): PropertyComplianceBuilder {
        propertyCompliance.electricalCertType = CertificateType.Eicr
        propertyCompliance.eicIssueDate = null
        propertyCompliance.eicrExpiryDate = expiryDate
        return this
    }

    fun withExpiredEicr(): PropertyComplianceBuilder = withEicrExpiryDate(LocalDate.now().minusDays(1))

    fun withEicIssueDate(issueDate: LocalDate = LocalDate.now()): PropertyComplianceBuilder {
        propertyCompliance.electricalCertType = CertificateType.Eic
        propertyCompliance.eicrExpiryDate = null
        propertyCompliance.eicIssueDate = issueDate
        return this
    }

    fun withElectricalSafetyCertProvideLater(provideLater: Boolean = true): PropertyComplianceBuilder {
        propertyCompliance.electricalSafetyCertProvideLater = provideLater
        return this
    }

    // Only sets the cert type, so any date already set stays in the column for the previous type.
    // To build an EIC or EICR with a date, use withEic or withEicIssueDate, or withEicr or withEicrExpiryDate.
    fun withElectricalCertType(certType: CertificateType? = CertificateType.Eicr): PropertyComplianceBuilder {
        propertyCompliance.electricalCertType = certType
        return this
    }

    // Individual EPC setters
    fun withEpcProvideLater(provideLater: Boolean = true): PropertyComplianceBuilder {
        propertyCompliance.epcProvideLater = provideLater
        return this
    }

    fun withTenancyStartedBeforeEpcExpiry(started: Boolean? = true): PropertyComplianceBuilder {
        propertyCompliance.tenancyStartedBeforeEpcExpiry = started
        return this
    }

    fun withEpc(
        expiryDate: LocalDate = LocalDate.now().plusYears(1),
        energyRating: String = "C",
        epcNumber: String = "0000-0000-0000-0000-0000",
    ): PropertyComplianceBuilder {
        propertyCompliance.epcNumber = epcNumber
        propertyCompliance.epcExpiryDate = expiryDate
        if (expiryDate.isBefore(LocalDate.now())) propertyCompliance.tenancyStartedBeforeEpcExpiry = false
        propertyCompliance.epcEnergyRating = energyRating
        return this
    }

    fun withExpiredEpc(): PropertyComplianceBuilder = this.withEpc(expiryDate = LocalDate.now().minusYears(1))

    fun withLowEpcRating(): PropertyComplianceBuilder {
        propertyCompliance.epcEnergyRating = "F"
        return this
    }

    fun withEpcExemption(exemption: EpcExemptionReason = EpcExemptionReason.DUE_FOR_DEMOLITION): PropertyComplianceBuilder {
        propertyCompliance.epcExemptionReason = exemption
        return this
    }

    fun withMeesExemption(exemption: MeesExemptionReason = MeesExemptionReason.PROPERTY_DEVALUATION): PropertyComplianceBuilder {
        propertyCompliance.epcMeesExemptionReason = exemption
        return this
    }

    companion object {
        fun createWithInDateCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithInDateCertsAndLowEpcRating(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .withEpc()
                .withLowEpcRating()
                .build()

        fun createWithInDateCertsAndLowEpcRatingAndMeesExemptionReason(
            exemption: MeesExemptionReason = MeesExemptionReason.PROPERTY_DEVALUATION,
            propertyIsOccupied: Boolean = false,
        ) = PropertyComplianceBuilder()
            .withHasGasSupply()
            .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
            .withGasSafetyCert()
            .withEicr()
            .withElectricalCertType()
            .withEpc()
            .withMeesExemption(exemption)
            .withLowEpcRating()
            .build()

        fun createWithExpiredCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withExpiredGasSafetyCert()
                .withExpiredEicr()
                .withElectricalCertType()
                .withExpiredEpc()
                .build()

        fun createWithExpiredCertsAndLowEpcRating(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withExpiredGasSafetyCert()
                .withExpiredEicr()
                .withElectricalCertType()
                .withExpiredEpc()
                .withLowEpcRating()
                .build()

        fun createWithGasAndElectricalSafetyExpiredCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withExpiredGasSafetyCert()
                .withExpiredEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithGasAndEpcExpiredCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withExpiredGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .withExpiredEpc()
                .build()

        fun createWithElectricalSafetyAndEpcExpiredCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withExpiredEicr()
                .withElectricalCertType()
                .withExpiredEpc()
                .build()

        fun createWithGasCertExpiredBeforeUpload(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withExpiredGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithElectricalSafetyExpiredBeforeUpload(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withExpiredEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithGasCertExpiredAfterUpload(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withExpiredGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithElectricalSafetyExpiredAfterUpload(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withEicr()
                .withExpiredEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithOnlyEpcExpiredCert(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .withExpiredEpc()
                .build()

        fun createWithGasElectricMissingAndEpcLowEnergy(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withHasGasSupply()
                .withElectricalCertType()
                .withEpc()
                .withLowEpcRating()
                .build()

        fun createWithCertExemptions(
            epcExemption: EpcExemptionReason = EpcExemptionReason.DUE_FOR_DEMOLITION,
            propertyIsOccupied: Boolean = false,
        ) = PropertyComplianceBuilder()
            .withHasGasSupply()
            .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
            .withGasSafetyCert()
            .withEicr()
            .withElectricalCertType()
            .withEpcExemption(epcExemption)
            .build()

        fun createWithMissingCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withHasGasSupply()
                .withElectricalCertType()
                .build()

        fun createWithGasAndElectricalSafetyMissingCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithGasAndEpcMissingCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withEicr()
                .withElectricalCertType()
                .build()

        fun createWithElectricalSafetyAndEpcMissingCerts(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withElectricalCertType()
                .withGasSafetyCert()
                .build()

        fun createWithOnlyGasMissingCert(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withHasGasSupply()
                .withEicr()
                .withElectricalCertType()
                .withEpc()
                .build()

        fun createWithOnlyElectricalSafetyMissingCert(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withElectricalCertType()
                .withGasSafetyCert()
                .withEpc()
                .build()

        fun createWithOnlyEpcMissingCert(propertyIsOccupied: Boolean = false) =
            PropertyComplianceBuilder()
                .withHasGasSupply()
                .withPropertyOwnershipWithOccupancy(propertyIsOccupied)
                .withGasSafetyCert()
                .withEicr()
                .withElectricalCertType()
                .build()
    }
}
