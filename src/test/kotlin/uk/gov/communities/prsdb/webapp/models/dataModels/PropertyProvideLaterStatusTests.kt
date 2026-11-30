package uk.gov.communities.prsdb.webapp.models.dataModels

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.EpcExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.FurnishedStatus
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.constants.enums.ReactivationTaskType
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.database.entity.License
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PropertyProvideLaterStatusTests {
    @ParameterizedTest
    @MethodSource("flags")
    fun `only true flags defer missing details`(flag: Boolean?) {
        val ownership = MockLandlordData.createPropertyOwnership(isOccupied = true)
        ownership.licenseProvideLater = flag
        ownership.tenancyProvideLater = flag
        val compliance =
            PropertyCompliance(
                propertyOwnership = ownership,
                gasSafetyCertProvideLater = flag,
                electricalSafetyCertProvideLater = flag,
                epcProvideLater = flag,
            )
        setCompliance(ownership, compliance)

        val status = PropertyProvideLaterStatus.from(ownership)

        assertEquals(flag == true, status.licensing)
        assertEquals(flag == true, status.tenancy)
        assertEquals(flag == true, status.gasSafety)
        assertEquals(flag == true, status.electricalSafety)
        assertEquals(flag == true, status.epc)
        assertEquals(if (flag == true) ReactivationTaskType.entries else emptyList(), status.tasks)
    }

    @Test
    fun `licensing remains deferred until a licence with a real type and number is recorded`() {
        val ownership = MockLandlordData.createPropertyOwnership(licenseProvideLater = true)

        fun deferred() = PropertyProvideLaterStatus.from(ownership).licensing

        assertTrue(deferred())

        ownership.license = License(LicensingType.SELECTIVE_LICENCE, " ")
        assertTrue(deferred())

        ownership.license = License(LicensingType.NO_LICENSING, "123")
        assertTrue(deferred())

        ownership.license = License(LicensingType.HMO_MANDATORY_LICENCE, "123")
        assertFalse(deferred())
    }

    @Test
    fun `tenancy requires occupied property and all applicable answers to not be deferred`() {
        val ownership = completeTenancy()

        fun deferred() = PropertyProvideLaterStatus.from(ownership).tenancy

        assertFalse(deferred())
        ownership.isOccupied = false
        assertTrue(deferred())
        ownership.isOccupied = true

        ownership.currentNumHouseholds = 0
        assertTrue(deferred())
        ownership.currentNumHouseholds = 1

        ownership.currentNumTenants = 0
        assertTrue(deferred())
        ownership.currentNumTenants = 1

        ownership.furnishedStatus = null
        assertTrue(deferred())
        ownership.furnishedStatus = FurnishedStatus.FURNISHED

        ownership.rentFrequency = null
        assertTrue(deferred())
        ownership.rentFrequency = RentFrequency.OTHER
        ownership.customRentFrequency = "per term"
        ownership.rentAmount = BigDecimal.ZERO
        assertTrue(deferred())
        ownership.rentAmount = BigDecimal.TEN

        ownership.billsIncludedList = "SOMETHING_ELSE"
        assertTrue(deferred())
        ownership.customBillsIncluded = "water"
        assertFalse(deferred())
        ownership.billsIncludedList = "UNKNOWN"
        assertTrue(deferred())
    }

    @Test
    fun `a recorded gas certificate date or no gas supply overrides deferral`() {
        val ownership = MockLandlordData.createPropertyOwnership()
        val compliance = PropertyCompliance(ownership, gasSafetyCertProvideLater = true)
        setCompliance(ownership, compliance)

        fun deferred() = PropertyProvideLaterStatus.from(ownership).gasSafety

        assertTrue(deferred())
        compliance.gasSafetyCertIssueDate = LocalDate.of(2020, 1, 1)
        compliance.hasGasSupply = true
        assertFalse(deferred())

        compliance.gasSafetyCertIssueDate = null
        compliance.hasGasSupply = false
        assertFalse(deferred())
    }

    @Test
    fun `electrical requires a recognised certificate type and its corresponding date to not be deferred`() {
        val ownership = MockLandlordData.createPropertyOwnership()
        val compliance = PropertyCompliance(ownership, electricalSafetyCertProvideLater = true)
        setCompliance(ownership, compliance)

        fun deferred() = PropertyProvideLaterStatus.from(ownership).electricalSafety

        assertTrue(deferred())
        compliance.eicrExpiryDate = LocalDate.of(2020, 1, 1)
        compliance.electricalCertType = CertificateType.GasSafetyCert
        assertTrue(deferred())
        compliance.electricalCertType = CertificateType.Eicr
        assertFalse(deferred())

        compliance.electricalCertType = CertificateType.Eic
        assertTrue(deferred())
        compliance.eicIssueDate = LocalDate.of(2010, 1, 1)
        assertFalse(deferred())
    }

    @Test
    fun `epc requires exemption or complete certificate details even when expired or low rated to not be deferred`() {
        val ownership = MockLandlordData.createPropertyOwnership()
        val compliance = PropertyCompliance(ownership, epcProvideLater = true)
        setCompliance(ownership, compliance)

        fun deferred() = PropertyProvideLaterStatus.from(ownership).epc

        assertTrue(deferred())
        compliance.epcUrl = "https://example.test/epc"
        assertTrue(deferred())
        compliance.epcExpiryDate = LocalDate.of(2020, 1, 1)
        assertTrue(deferred())
        compliance.epcEnergyRating = "G"
        assertFalse(deferred())

        compliance.epcUrl = " "
        assertTrue(deferred())
        compliance.epcExemptionReason = EpcExemptionReason.DUE_FOR_DEMOLITION
        assertFalse(deferred())
    }

    @Test
    fun `missing compliance has no stored compliance deferrals`() {
        val ownership = completeTenancy()
        val status = PropertyProvideLaterStatus.from(ownership)
        assertFalse(status.gasSafety)
        assertFalse(status.electricalSafety)
        assertFalse(status.epc)
        assertTrue(status.tasks.isEmpty())
    }

    private fun setCompliance(
        ownership: PropertyOwnership,
        compliance: PropertyCompliance,
    ) {
        ReflectionTestUtils.setField(ownership, "propertyCompliance", compliance)
    }

    private fun completeTenancy(): PropertyOwnership =
        MockLandlordData.createPropertyOwnership(
            isOccupied = true,
            currentNumHouseholds = 1,
            currentNumTenants = 1,
            furnishedStatus = FurnishedStatus.FURNISHED,
            rentFrequency = RentFrequency.MONTHLY,
            rentAmount = BigDecimal.TEN,
            tenancyProvideLater = true,
        )

    companion object {
        @JvmStatic
        fun flags(): List<Boolean?> = listOf(true, false, null)
    }
}
