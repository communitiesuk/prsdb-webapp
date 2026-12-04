package uk.gov.communities.prsdb.webapp.models.dataModels

import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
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

    @ParameterizedTest(name = "{0} -> deferred = {1}")
    @MethodSource("licences")
    fun `licensing is deferred until a licence with a real type and number is recorded`(
        license: License?,
        expectedDeferredStatus: Boolean,
    ) {
        val ownership = MockLandlordData.createPropertyOwnership(licenseProvideLater = true)
        ownership.license = license

        assertEquals(expectedDeferredStatus, PropertyProvideLaterStatus.from(ownership).licensing)
    }

    @ParameterizedTest(name = "{0} -> deferred = {1}")
    @MethodSource("tenancies")
    fun `tenancy requires occupied property and all applicable answers to not be deferred`(
        modify: (PropertyOwnership) -> Unit,
        expectedDeferredStatus: Boolean,
    ) {
        val ownership = completeTenancy()
        modify(ownership)

        assertEquals(expectedDeferredStatus, PropertyProvideLaterStatus.from(ownership).tenancy)
    }

    @ParameterizedTest(name = "hasGasSupply={0}, issueDate={1} -> deferred = {2}")
    @MethodSource("gasDetails")
    fun `a recorded gas certificate date or no gas supply overrides deferral`(
        hasGasSupply: Boolean?,
        issueDate: LocalDate?,
        expectedDeferredStatus: Boolean,
    ) {
        val ownership = MockLandlordData.createPropertyOwnership()
        val compliance = PropertyCompliance(ownership, gasSafetyCertProvideLater = true)
        compliance.hasGasSupply = hasGasSupply
        compliance.gasSafetyCertIssueDate = issueDate
        setCompliance(ownership, compliance)

        assertEquals(expectedDeferredStatus, PropertyProvideLaterStatus.from(ownership).gasSafety)
    }

    @ParameterizedTest(name = "certType={0}, eicIssueDate={1}, eicrExpiryDate={2} -> deferred = {3}")
    @MethodSource("electricalDetails")
    fun `electrical requires a recognised certificate type and its corresponding date to not be deferred`(
        certType: CertificateType?,
        eicIssueDate: LocalDate?,
        eicrExpiryDate: LocalDate?,
        expectedDeferredStatus: Boolean,
    ) {
        val ownership = MockLandlordData.createPropertyOwnership()
        val compliance = PropertyCompliance(ownership, electricalSafetyCertProvideLater = true)
        compliance.electricalCertType = certType
        compliance.eicIssueDate = eicIssueDate
        compliance.eicrExpiryDate = eicrExpiryDate
        setCompliance(ownership, compliance)

        assertEquals(expectedDeferredStatus, PropertyProvideLaterStatus.from(ownership).electricalSafety)
    }

    @ParameterizedTest(name = "epcNumber={0}, expiry={1}, rating={2}, exemption={3} -> deferred = {4}")
    @MethodSource("epcDetails")
    fun `epc requires exemption or complete certificate details even when expired or low rated to not be deferred`(
        epcNumber: String?,
        expiryDate: LocalDate?,
        energyRating: String?,
        exemptionReason: EpcExemptionReason?,
        expectedDeferredStatus: Boolean,
    ) {
        val ownership = MockLandlordData.createPropertyOwnership()
        val compliance = PropertyCompliance(ownership, epcProvideLater = true)
        compliance.epcNumber = epcNumber
        compliance.epcExpiryDate = expiryDate
        compliance.epcEnergyRating = energyRating
        compliance.epcExemptionReason = exemptionReason
        setCompliance(ownership, compliance)

        assertEquals(expectedDeferredStatus, PropertyProvideLaterStatus.from(ownership).epc)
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
        private val PAST_DATE = LocalDate.of(2020, 1, 1)

        @JvmStatic
        fun flags(): List<Boolean?> = listOf(true, false, null)

        @JvmStatic
        fun licences() =
            listOf(
                Arguments.of(named("no licence", null), true),
                Arguments.of(named("blank number", License(LicensingType.SELECTIVE_LICENCE, " ")), true),
                Arguments.of(named("no licensing type", License(LicensingType.NO_LICENSING, "123")), true),
                Arguments.of(named("licenced type and number", License(LicensingType.HMO_MANDATORY_LICENCE, "123")), false),
            )

        @JvmStatic
        fun tenancies() =
            listOf(
                tenancyCase("complete tenancy", false) {},
                tenancyCase("unoccupied", true) { it.isOccupied = false },
                tenancyCase("no households", true) { it.currentNumHouseholds = 0 },
                tenancyCase("no tenants", true) { it.currentNumTenants = 0 },
                tenancyCase("no furnished status", true) { it.furnishedStatus = null },
                tenancyCase("no rent frequency", true) { it.rentFrequency = null },
                tenancyCase("other rent frequency without custom value", true) { it.rentFrequency = RentFrequency.OTHER },
                tenancyCase("other rent frequency with custom value", false) {
                    it.rentFrequency = RentFrequency.OTHER
                    it.customRentFrequency = "per term"
                },
                tenancyCase("zero rent", true) { it.rentAmount = BigDecimal.ZERO },
                tenancyCase("something else bill without custom value", true) { it.billsIncludedList = "SOMETHING_ELSE" },
                tenancyCase("something else bill with custom value", false) {
                    it.billsIncludedList = "SOMETHING_ELSE"
                    it.customBillsIncluded = "water"
                },
                tenancyCase("unrecognised bill", true) { it.billsIncludedList = "UNKNOWN" },
            )

        private fun tenancyCase(
            description: String,
            expectedDeferred: Boolean,
            modify: (PropertyOwnership) -> Unit,
        ) = Arguments.of(named(description, modify), expectedDeferred)

        @JvmStatic
        fun gasDetails() =
            listOf(
                Arguments.of(null, null, true),
                Arguments.of(true, null, true),
                Arguments.of(true, PAST_DATE, false),
                Arguments.of(false, null, false),
            )

        @JvmStatic
        fun electricalDetails() =
            listOf(
                Arguments.of(null, null, null, true),
                Arguments.of(CertificateType.GasSafetyCert, null, PAST_DATE, true),
                Arguments.of(CertificateType.Eicr, null, null, true),
                Arguments.of(CertificateType.Eicr, null, PAST_DATE, false),
                Arguments.of(CertificateType.Eic, null, PAST_DATE, true),
                Arguments.of(CertificateType.Eic, PAST_DATE, null, false),
            )

        @JvmStatic
        fun epcDetails() =
            listOf(
                Arguments.of(null, null, null, null, true),
                Arguments.of("0000-0000-0000-0961-0832", null, null, null, true),
                Arguments.of("0000-0000-0000-0961-0832", PAST_DATE, null, null, true),
                Arguments.of("0000-0000-0000-0961-0832", PAST_DATE, "G", null, false),
                Arguments.of(" ", PAST_DATE, "G", null, true),
                Arguments.of(" ", PAST_DATE, "G", EpcExemptionReason.DUE_FOR_DEMOLITION, false),
            )
    }
}
