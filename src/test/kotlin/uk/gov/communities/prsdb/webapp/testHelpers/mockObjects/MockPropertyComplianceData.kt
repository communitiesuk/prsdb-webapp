package uk.gov.communities.prsdb.webapp.testHelpers.mockObjects

import kotlinx.datetime.DateTimeUnit.Companion.DAY
import kotlinx.datetime.DateTimeUnit.Companion.YEAR
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import org.mockito.kotlin.mock
import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.EpcExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.constants.enums.MeesExemptionReason
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.models.dataModels.ComplianceStatusDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.ElectricalSafetyDetailsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.EpcDetailsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.GasSafetyDetailsDataModel
import uk.gov.communities.prsdb.webapp.services.AfterPdjb1666EicDateService
import uk.gov.communities.prsdb.webapp.services.PropertyComplianceService
import java.time.Instant
import java.time.LocalDate

class MockPropertyComplianceData {
    companion object {
        fun createPropertyCompliance(
            propertyOwnership: PropertyOwnership = MockLandlordData.createPropertyOwnership(),
            gasSafetyFileUploads: List<FileUpload> =
                listOf(FileUpload(FileUploadStatus.QUARANTINED, "gas-safety", "pdf", "etag", "versionId")),
            gasSafetyCertIssueDate: LocalDate? = defaultGasAndEicrIssueDate,
            hasGasSupply: Boolean = true,
            eicrExpiryDate: LocalDate? = defaultElectricalSafetyExpiryDate,
            eicIssueDate: LocalDate? = null,
            electricalCertType: CertificateType? = CertificateType.Eicr,
            epcNumber: String? = "0000-0000-0000-0000-0000",
            epcExpiryDate: LocalDate? = defaultEpcExpiryDate,
            tenancyStartedBeforeEpcExpiry: Boolean? = null,
            epcEnergyRating: String? = defaultGoodEpcEnergyRating,
            epcExemptionReason: EpcExemptionReason? = null,
            epcMeesExemptionReason: MeesExemptionReason? = null,
        ) = PropertyCompliance(
            propertyOwnership = propertyOwnership,
            gasSafetyCertIssueDate = gasSafetyCertIssueDate,
            hasGasSupply = hasGasSupply,
            gasSafetyFileUploads = gasSafetyFileUploads.toMutableList(),
            eicrExpiryDate = eicrExpiryDate,
            eicIssueDate = eicIssueDate,
            electricalCertType = electricalCertType,
            epcNumber = epcNumber,
            epcExpiryDate = epcExpiryDate,
            tenancyStartedBeforeEpcExpiry = tenancyStartedBeforeEpcExpiry,
            epcEnergyRating = epcEnergyRating,
            epcExemptionReason = epcExemptionReason,
            epcMeesExemptionReason = epcMeesExemptionReason,
        )

        fun createGasSafetyDetailsDataModel(
            hasGasSupply: Boolean = true,
            issueDate: LocalDate? = null,
            uploadIds: List<Long> = emptyList(),
        ) = GasSafetyDetailsDataModel(hasGasSupply, issueDate, uploadIds)

        fun createElectricalSafetyDetailsDataModel(
            certType: CertificateType? = null,
            eicrExpiryDate: LocalDate? = null,
            eicIssueDate: LocalDate? = null,
            eicExpiryDate: LocalDate? = null,
            uploadIds: List<Long> = emptyList(),
        ) = ElectricalSafetyDetailsDataModel(certType, eicrExpiryDate, eicIssueDate, eicExpiryDate, uploadIds)

        fun createEpcDetailsDataModel(
            certificateNumber: String? = null,
            expiryDate: LocalDate? = null,
            energyRating: String? = null,
            tenancyStartedBeforeExpiry: Boolean? = null,
            exemptionReason: EpcExemptionReason? = null,
            meesExemptionReason: MeesExemptionReason? = null,
        ) = EpcDetailsDataModel(
            certificateNumber,
            expiryDate,
            energyRating,
            tenancyStartedBeforeExpiry,
            exemptionReason,
            meesExemptionReason,
        )

        fun createPropertyComplianceForOwnership(
            propertyOwnership: PropertyOwnership,
            createdDate: Instant = propertyOwnership.getMostRecentlyUpdated(),
        ): PropertyCompliance {
            val compliance = createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", createdDate)
            ReflectionTestUtils.setField(propertyOwnership, "propertyCompliance", compliance)
            return compliance
        }

        val defaultGasAndEicrIssueDate = DateTimeHelper().getCurrentDateInUK().toJavaLocalDate()
        val defaultElectricalSafetyExpiryDate = DateTimeHelper().getCurrentDateInUK().plus(1, YEAR).toJavaLocalDate()
        val defaultEpcExpiryDate = DateTimeHelper().getCurrentDateInUK().plus(5, DAY).toJavaLocalDate()
        val defaultGoodEpcEnergyRating = "C"

        // Derives dates and statuses through the real service so tests do not duplicate the production rules.
        val statusDerivingService: PropertyComplianceService by lazy {
            PropertyComplianceService(
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                AfterPdjb1666EicDateService(),
                MockFeatureFlagConfig.createFeatureFlagManagerWithGas14MonthExpiryEnabled(),
            )
        }

        fun createComplianceStatus(propertyCompliance: PropertyCompliance): ComplianceStatusDataModel =
            statusDerivingService.getComplianceStatus(propertyCompliance)
    }
}
