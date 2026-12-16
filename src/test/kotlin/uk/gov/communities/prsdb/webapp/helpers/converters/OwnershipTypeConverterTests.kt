package uk.gov.communities.prsdb.webapp.helpers.converters

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipType
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipTypeBeforePdjb955

// TODO PDJB-2019: delete this class with OwnershipTypeConverter once the legacy enum is gone.
class OwnershipTypeConverterTests {
    @ParameterizedTest
    @MethodSource("provideLegacyToCurrentMappings")
    fun `legacy ownership types map to the ordinals the V1_62_0 migration and seed scripts backfill`(
        legacy: OwnershipTypeBeforePdjb955,
        expected: OwnershipType,
    ) {
        // Arrange - these pairs are duplicated in the CASE expression in V1_62_0 and in every seed
        // script. If this fails, the enum declaration order has changed and that SQL is now wrong.
        val expectedOrdinalPairs = mapOf(0 to 2, 1 to 1, 2 to 3, 3 to 5)

        // Act, Assert
        assertEquals(expectedOrdinalPairs[legacy.ordinal], expected.ordinal)
    }

    @ParameterizedTest
    @MethodSource("provideCurrentToBeforePdjb955Mappings")
    fun `convertToBeforePdjb955 maps each ownership type to its beforePdjb955 equivalent`(
        ownershipType: OwnershipType,
        expected: OwnershipTypeBeforePdjb955,
    ) {
        // Act
        val result = OwnershipTypeConverter.convertToBeforePdjb955(ownershipType)

        // Assert
        assertEquals(expected, result)
    }

    companion object {
        @JvmStatic
        fun provideLegacyToCurrentMappings() =
            listOf(
                Arguments.of(OwnershipTypeBeforePdjb955.FREEHOLD, OwnershipType.SOLE_FREEHOLD),
                Arguments.of(OwnershipTypeBeforePdjb955.LEASEHOLD, OwnershipType.LEASEHOLD_ONLY),
                Arguments.of(OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD, OwnershipType.JOINT_TENANTS),
                Arguments.of(OwnershipTypeBeforePdjb955.COMMONHOLD, OwnershipType.COMMONHOLD),
            )

        @JvmStatic
        fun provideCurrentToBeforePdjb955Mappings() =
            listOf(
                Arguments.of(OwnershipType.NONE, OwnershipTypeBeforePdjb955.LEASEHOLD),
                Arguments.of(OwnershipType.LEASEHOLD_ONLY, OwnershipTypeBeforePdjb955.LEASEHOLD),
                Arguments.of(OwnershipType.SOLE_FREEHOLD, OwnershipTypeBeforePdjb955.FREEHOLD),
                Arguments.of(OwnershipType.JOINT_TENANTS, OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD),
                Arguments.of(OwnershipType.TENANTS_IN_COMMON, OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD),
                Arguments.of(OwnershipType.COMMONHOLD, OwnershipTypeBeforePdjb955.COMMONHOLD),
                Arguments.of(OwnershipType.SHARE_OF_SOLE_FREEHOLD, OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD),
                Arguments.of(OwnershipType.SHARE_OF_JOINT_TENANTS, OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD),
                Arguments.of(OwnershipType.SHARE_OF_TENANTS_IN_COMMON, OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD),
                Arguments.of(OwnershipType.SHARE_OF_COMMONHOLD, OwnershipTypeBeforePdjb955.COMMONHOLD),
            )
    }
}
