package uk.gov.communities.prsdb.webapp.database.entity

import kotlinx.datetime.toJavaLocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.communities.prsdb.webapp.constants.EIC_VALIDITY_YEARS
import uk.gov.communities.prsdb.webapp.constants.GAS_SAFETY_CERT_VALIDITY_MONTHS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.exceptions.UnexpectedElectricalCertTypeException
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.testHelpers.builders.PropertyComplianceBuilder
import java.time.LocalDate

class PropertyComplianceTests {
    @Test
    fun `Calculated expiryDate values are correct when dates exist`() {
        val arbitraryIssueDate = LocalDate.of(2023, 1, 1)
        val arbitraryElectricalSafetyExpiryDate = LocalDate.of(2028, 1, 1)
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withGasSafetyCert(arbitraryIssueDate)
                .withEicr(arbitraryElectricalSafetyExpiryDate)
                .build()

        val expectedGasExpiryDate = arbitraryIssueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong())
        assertEquals(expectedGasExpiryDate, propertyCompliance.gasSafetyCertExpiryDate)
        assertEquals(arbitraryElectricalSafetyExpiryDate, propertyCompliance.eicrExpiryDate)
    }

    @Test
    fun `Calculated expiryDate values are null when issue dates do not exist`() {
        val propertyCompliance = PropertyComplianceBuilder().build()

        assertNull(propertyCompliance.gasSafetyCertExpiryDate)
        assertNull(propertyCompliance.eicrExpiryDate)
    }

    @ParameterizedTest(name = "{1} when expiry date {0}")
    @MethodSource("provideGasCertExpiryDates")
    fun `isGasSafetyCertExpired is`(
        expiryDate: LocalDate,
        expectedIsExpired: Boolean,
    ) {
        val issueDate = expiryDate.minusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong())
        // Month lengths vary, so some dates e.g. 31st January will clamp to November 30th when subtracting 14 months
        // In the codebase this is fine, but it means that if a test is run on 31st January then:
        //   Today - 14 months == 30th November
        //   Yesterday - 14 months == 30th November
        // So now our test isn't actually testing anything!
        // This is quite a rare edge case, so just skip the test if any clamping happened when working out the expiry date
        assumeTrue(
            issueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()) == expiryDate,
            "No gas certificate issue date expires on $expiryDate",
        )

        val propertyCompliance = PropertyComplianceBuilder().withGasSafetyCert(issueDate).build()
        assertEquals(expectedIsExpired, propertyCompliance.isGasSafetyCertExpired)
    }

    @ParameterizedTest(name = "{1} when expiry date {0}")
    @MethodSource("provideElectricalSafetyExpiryDates")
    fun `isElectricalSafetyExpired is true only once the EIC expiry date has passed`(
        expiryDate: LocalDate,
        expectedIsExpired: Boolean,
    ) {
        val issueDate = expiryDate.minusYears(EIC_VALIDITY_YEARS.toLong())
        // When run on 29th February, subtracting 5 years clamps to 28th February, which expires on 28th February.
        // No EIC expires on 29th February, so skip the test if any clamping happened when working out the expiry date
        assumeTrue(
            issueDate.plusYears(EIC_VALIDITY_YEARS.toLong()) == expiryDate,
            "No EIC issue date expires on $expiryDate",
        )

        val propertyCompliance = PropertyComplianceBuilder().withEic(issueDate).build()
        assertEquals(expectedIsExpired, propertyCompliance.isElectricalSafetyExpired)
    }

    @ParameterizedTest(name = "{1} when expiry date {0}")
    @MethodSource("provideElectricalSafetyExpiryDates")
    fun `isElectricalSafetyExpired is true only once the EICR expiry date has passed`(
        expiryDate: LocalDate,
        expectedIsExpired: Boolean,
    ) {
        val propertyCompliance = PropertyComplianceBuilder().withEicr(expiryDate).build()
        assertEquals(expectedIsExpired, propertyCompliance.isElectricalSafetyExpired)
    }

    @Test
    fun `electrical safety getters throw when an electrical date is stored without a cert type`() {
        val withEicrExpiryDate =
            PropertyComplianceBuilder().withEicrExpiryDate(currentDate.minusYears(1)).withElectricalCertType(null).build()
        val withEicIssueDate =
            PropertyComplianceBuilder().withEicIssueDate(currentDate.minusYears(1)).withElectricalCertType(null).build()

        listOf(withEicrExpiryDate, withEicIssueDate).forEach { propertyCompliance ->
            assertThrows<UnexpectedElectricalCertTypeException> { propertyCompliance.electricalSafetyExpiryDate }
            assertThrows<UnexpectedElectricalCertTypeException> { propertyCompliance.isElectricalSafetyExpired }
            assertThrows<UnexpectedElectricalCertTypeException> { propertyCompliance.isElectricalSafetyMissing }
        }
    }

    @Test
    fun `isElectricalSafetyExpired returns null when there is no electrical certificate`() {
        val propertyCompliance = PropertyComplianceBuilder().build()

        assertNull(propertyCompliance.isElectricalSafetyExpired)
    }

    @Test
    fun `isElectricalSafetyMissing is true when there is no electrical certificate`() {
        val propertyCompliance = PropertyComplianceBuilder().build()

        assertTrue(propertyCompliance.isElectricalSafetyMissing)
    }

    @Test
    fun `isElectricalSafetyMissing is false when an electrical certificate is present`() {
        val propertyCompliance = PropertyComplianceBuilder().withEicr().build()

        assertFalse(propertyCompliance.isElectricalSafetyMissing)
    }

    @Test
    fun `electricalSafetyExpiryDate is five years after the stored issue date for an EIC`() {
        val propertyCompliance = PropertyComplianceBuilder().withEicIssueDate(LocalDate.of(2025, 6, 1)).build()

        assertEquals(LocalDate.of(2030, 6, 1), propertyCompliance.electricalSafetyExpiryDate)
    }

    @Test
    fun `electricalSafetyExpiryDate is null for an EIC with no stored issue date`() {
        val propertyCompliance = PropertyComplianceBuilder().withElectricalCertType(CertificateType.Eic).build()

        assertNull(propertyCompliance.electricalSafetyExpiryDate)
    }

    @Test
    fun `electricalSafetyExpiryDate is the stored expiry date for an EICR`() {
        val storedExpiryDate = LocalDate.of(2030, 6, 1)
        val propertyCompliance = PropertyComplianceBuilder().withEicr(expiryDate = storedExpiryDate).build()

        assertEquals(storedExpiryDate, propertyCompliance.electricalSafetyExpiryDate)
    }

    @ParameterizedTest(name = "{1} when expiry date {0}")
    @MethodSource("provideEpcExpiryDates")
    fun `isEpcExpired is`(
        expiryDate: LocalDate,
        expectedIsExpired: Boolean,
    ) {
        val propertyCompliance = PropertyComplianceBuilder().withEpc(expiryDate).build()
        assertEquals(expectedIsExpired, propertyCompliance.isEpcExpired)
    }

    @ParameterizedTest(name = "{1} when certs {0}")
    @MethodSource("providePropertyCompliancesWithExpectedExpiryStatuses")
    fun `isXExpired returns`(
        propertyCompliance: PropertyCompliance,
        expectedIsXExpired: Boolean?,
    ) {
        assertEquals(expectedIsXExpired, propertyCompliance.isGasSafetyCertExpired)
        assertEquals(expectedIsXExpired, propertyCompliance.isElectricalSafetyExpired)
        assertEquals(expectedIsXExpired, propertyCompliance.isEpcExpired)
    }

    @Test
    fun `isEpcExpired returns true when expiry date has passed even if tenancy started before expiry`() {
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withEpc(expiryDate = currentDate.minusYears(1))
                .withTenancyStartedBeforeEpcExpiry()
                .build()

        assertTrue(propertyCompliance.isEpcExpired!!)
    }

    @ParameterizedTest(name = "{2} when {0} and certificate issue date is {1}")
    @MethodSource("provideGasSafetyCertMissingStatuses")
    fun `isGasSafetyCertMissing returns`(
        hasGasSupply: Boolean?,
        issueDate: LocalDate?,
        expectedIsMissing: Boolean?,
    ) {
        val propertyCompliance =
            PropertyCompliance().apply {
                this.hasGasSupply = hasGasSupply
                gasSafetyCertIssueDate = issueDate
            }

        assertEquals(expectedIsMissing, propertyCompliance.isGasSafetyCertMissing)
    }

    @ParameterizedTest(name = "{1} when certs {0}")
    @MethodSource("providePropertyCompliancesWithExpectedEpcFaultStatuses")
    fun `epcHasFaults returns`(
        propertyCompliance: PropertyCompliance,
        expectedEpcHasFaults: Boolean,
    ) {
        assertEquals(expectedEpcHasFaults, propertyCompliance.epcHasFaults)
    }

    @ParameterizedTest(name = "{1} when EPC rating {0}")
    @MethodSource("providePropertyCompliancesWithEpcRatingStatuses")
    fun `isEpcRatingLow returns`(
        propertyCompliance: PropertyCompliance,
        expectedIsEpcRatingLow: Boolean?,
    ) {
        assertEquals(expectedIsEpcRatingLow, propertyCompliance.isEpcRatingLow)
    }

    companion object {
        private val currentDate = DateTimeHelper().getCurrentDateInUK().toJavaLocalDate()

        private val propertyComplianceStatuses =
            arrayOf(
                named("are in date", PropertyComplianceBuilder.createWithInDateCerts()),
                named("are expired", PropertyComplianceBuilder.createWithExpiredCerts()),
                named("are missing", PropertyComplianceBuilder.createWithMissingCerts()),
            )

        private val lowEpcNoMeesPropertyCompliance =
            PropertyComplianceBuilder()
                .withEpc()
                .withLowEpcRating()
                .build()

        private val lowEpcWithMeesPropertyCompliance =
            PropertyComplianceBuilder()
                .withEpc()
                .withLowEpcRating()
                .withMeesExemption()
                .build()

        @JvmStatic
        private fun provideGasCertExpiryDates() =
            arrayOf(
                arguments(named("was yesterday", currentDate.minusDays(1)), true),
                arguments(named("is today", currentDate), false),
                arguments(named("is tomorrow", currentDate.plusDays(1)), false),
            )

        @JvmStatic
        private fun provideElectricalSafetyExpiryDates() =
            arrayOf(
                arguments(named("was yesterday", currentDate.minusDays(1)), true),
                arguments(named("is today", currentDate), false),
                arguments(named("is tomorrow", currentDate.plusDays(1)), false),
            )

        @JvmStatic
        private fun provideEpcExpiryDates() =
            arrayOf(
                arguments(named("was yesterday", currentDate.minusDays(1)), true),
                arguments(named("is today", currentDate), false),
                arguments(named("is tomorrow", currentDate.plusDays(1)), false),
            )

        @JvmStatic
        private fun providePropertyCompliancesWithExpectedExpiryStatuses() =
            propertyComplianceStatuses.withExpectedStatuses(arrayOf(false, true, null))

        @JvmStatic
        private fun provideGasSafetyCertMissingStatuses() =
            arrayOf(
                arguments(named("has gas supply", true), null, true),
                arguments(named("has gas supply", true), named("today", currentDate), false),
                arguments(named("doesn't have gas supply", false), null, false),
                arguments(named("doesn't have gas supply", false), named("today", currentDate), false),
                arguments(named("gas supply status is unknown", null), null, null),
                arguments(named("gas supply status is unknown", null), named("today", currentDate), null),
            )

        @JvmStatic
        private fun providePropertyCompliancesWithExpectedEpcFaultStatuses() =
            propertyComplianceStatuses.withExpectedStatuses(arrayOf(false, false, true)) +
                listOf(
                    arguments(named("have a low EPC rating with no MEES exemption", lowEpcNoMeesPropertyCompliance), true),
                    arguments(named("have a low EPC rating with a MEES exemption", lowEpcWithMeesPropertyCompliance), false),
                )

        @JvmStatic
        private fun providePropertyCompliancesWithEpcRatingStatuses() =
            arrayOf(
                arguments(named("is high", PropertyComplianceBuilder().withEpc().build()), false),
                arguments(named("is low and there's a MEES exemption", lowEpcWithMeesPropertyCompliance), false),
                arguments(named("is low and there's no MEES exemption", lowEpcNoMeesPropertyCompliance), true),
                arguments(named("does not exist", PropertyComplianceBuilder().build()), null),
            )

        private fun Array<Named<PropertyCompliance>>.withExpectedStatuses(expectedStatuses: Array<Boolean?>) =
            this.zip(expectedStatuses).map { (namedCompliance, expectedStatus) -> arguments(namedCompliance, expectedStatus) }
    }
}
