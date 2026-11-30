package uk.gov.communities.prsdb.webapp.models.dataModels

import uk.gov.communities.prsdb.webapp.constants.enums.BillsIncluded
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.constants.enums.ReactivationTaskType
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import java.math.BigDecimal

data class PropertyProvideLaterStatus(
    val licensing: Boolean,
    val gasSafety: Boolean,
    val electricalSafety: Boolean,
    val epc: Boolean,
    val tenancy: Boolean,
) {
    val tasks: List<ReactivationTaskType>
        get() =
            ReactivationTaskType.entries.filter {
                when (it) {
                    ReactivationTaskType.LICENSING -> licensing
                    ReactivationTaskType.GAS_SAFETY -> gasSafety
                    ReactivationTaskType.ELECTRICAL_SAFETY -> electricalSafety
                    ReactivationTaskType.EPC -> epc
                    ReactivationTaskType.TENANCY_DETAILS -> tenancy
                }
            }

    companion object {
        fun from(ownership: PropertyOwnership): PropertyProvideLaterStatus {
            val compliance = ownership.propertyCompliance
            return PropertyProvideLaterStatus(
                licensing = ownership.licenseProvideLater == true && !hasLicence(ownership),
                gasSafety = compliance?.gasSafetyCertProvideLater == true && !hasGasDetails(compliance),
                electricalSafety = compliance?.electricalSafetyCertProvideLater == true && !hasElectricalDetails(compliance),
                epc = compliance?.epcProvideLater == true && !hasEpcDetails(compliance),
                tenancy = ownership.tenancyProvideLater == true && !hasTenancyDetails(ownership),
            )
        }

        private fun hasLicence(ownership: PropertyOwnership): Boolean =
            ownership.license?.let {
                it.licenseType in LicensingType.licencedEntries && it.licenseNumber.isNotBlank()
            } == true

        private fun hasTenancyDetails(ownership: PropertyOwnership): Boolean =
            ownership.isOccupied &&
                ownership.currentNumHouseholds > 0 &&
                ownership.currentNumTenants > 0 &&
                ownership.furnishedStatus != null &&
                ownership.rentFrequency != null &&
                (ownership.rentFrequency != RentFrequency.OTHER || !ownership.customRentFrequency.isNullOrBlank()) &&
                (ownership.rentAmount?.let { it > BigDecimal.ZERO } == true) &&
                hasValidBills(ownership)

        private fun hasValidBills(ownership: PropertyOwnership): Boolean {
            val billsString = ownership.billsIncludedList ?: return true
            val bills = billsString.split(",")
            return bills.isNotEmpty() &&
                bills.all { bill -> BillsIncluded.entries.any { it.name == bill } } &&
                (BillsIncluded.SOMETHING_ELSE.name !in bills || !ownership.customBillsIncluded.isNullOrBlank())
        }

        private fun hasGasDetails(compliance: PropertyCompliance): Boolean =
            compliance.hasGasSupply == false ||
                (compliance.hasGasSupply == true && compliance.gasSafetyCertIssueDate != null)

        private fun hasElectricalDetails(compliance: PropertyCompliance): Boolean =
            when (compliance.electricalCertType) {
                CertificateType.Eic -> compliance.eicIssueDate != null
                CertificateType.Eicr -> compliance.eicrExpiryDate != null
                CertificateType.GasSafetyCert, null -> false
            }

        private fun hasEpcDetails(compliance: PropertyCompliance): Boolean =
            compliance.epcExemptionReason != null ||
                (
                    !compliance.epcUrl.isNullOrBlank() &&
                        compliance.epcExpiryDate != null &&
                        !compliance.epcEnergyRating.isNullOrBlank()
                )
    }
}
