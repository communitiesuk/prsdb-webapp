package uk.gov.communities.prsdb.webapp.database.entity

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.constants.PROVIDE_LATER_DEADLINE_DAYS
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.Instant
import java.time.LocalDate

class PropertyOwnershipTests {
    @Test
    fun `renewalDate is exposed on the entity`() {
        val property = MockLandlordData.createPropertyOwnership(renewalDate = LocalDate.of(2027, 2, 1))

        assertEquals(LocalDate.of(2027, 2, 1), property.renewalDate)
    }

    @Test
    fun `paidForUntil defaults to the renewal date when not specified`() {
        val property = MockLandlordData.createPropertyOwnership(renewalDate = LocalDate.of(2027, 2, 1))

        assertEquals(LocalDate.of(2027, 2, 1), property.paidForUntil)
    }

    @Test
    fun `paidForUntil can be set independently of the renewal date`() {
        val property =
            MockLandlordData.createPropertyOwnership(
                renewalDate = LocalDate.of(2028, 2, 1),
                paidForUntil = LocalDate.of(2027, 2, 1),
            )

        assertEquals(LocalDate.of(2027, 2, 1), property.paidForUntil)
        assertEquals(LocalDate.of(2028, 2, 1), property.renewalDate)
    }

    @Test
    fun `isOwnedBy is true when the landlord is one of multiple owners`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        val coLandlord = MockLandlordData.createIndividualLandlord(name = "coLandlord")
        val property = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(landlord, coLandlord))

        assertTrue(property.isOwnedBy(landlord))
    }

    @Test
    fun `isOwnedBy is false when the landlord is not an owner`() {
        val owner = MockLandlordData.createIndividualLandlord()
        val otherLandlord = MockLandlordData.createIndividualLandlord()
        val property = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(owner))

        assertFalse(property.isOwnedBy(otherLandlord))
    }

    @Test
    fun `isSolelyOwnedBy is true when the landlord is the only owner`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        val property = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(landlord))

        assertTrue(property.isSolelyOwnedBy(landlord))
    }

    @Test
    fun `isSolelyOwnedBy is false when the only owner is a different landlord`() {
        val owner = MockLandlordData.createIndividualLandlord()
        val otherLandlord = MockLandlordData.createIndividualLandlord()
        val property = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(owner))

        assertFalse(property.isSolelyOwnedBy(otherLandlord))
    }

    @Test
    fun `isSolelyOwnedBy is false when the property has multiple owners including the landlord`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        val coLandlord = MockLandlordData.createIndividualLandlord(name = "coLandlord")
        val property = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(landlord, coLandlord))

        assertFalse(property.isSolelyOwnedBy(landlord))
    }

    @Test
    fun `getOwnershipStructureMostRecentlyUpdated returns the latest of the ownership, freeholder and superior landlord dates`() {
        val property = MockLandlordData.createPropertyOwnership(createdDate = Instant.parse("2025-01-01T00:00:00Z"))
        property.freeholders.add(MockLandlordData.createFreeholder(property).withCreatedDate("2025-03-01T00:00:00Z"))
        property.superiorLandlords.add(
            MockLandlordData.createSuperiorLandlord(property).withCreatedDate("2025-02-01T00:00:00Z"),
        )

        assertEquals(Instant.parse("2025-03-01T00:00:00Z"), property.getOwnershipStructureMostRecentlyUpdated())
    }

    @Test
    fun `getOwnershipStructureMostRecentlyUpdated returns the ownership date when there are no freeholders or superior landlords`() {
        val property = MockLandlordData.createPropertyOwnership(createdDate = Instant.parse("2025-01-01T00:00:00Z"))

        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), property.getOwnershipStructureMostRecentlyUpdated())
    }

    @Test
    fun `getPropertyManagerMostRecentlyUpdated returns the property manager date when it is the latest`() {
        val property = MockLandlordData.createPropertyOwnership(createdDate = Instant.parse("2025-01-01T00:00:00Z"))
        property.propertyManager = MockLandlordData.createPropertyManager(createdDate = Instant.parse("2025-02-01T00:00:00Z"))

        assertEquals(Instant.parse("2025-02-01T00:00:00Z"), property.getPropertyManagerMostRecentlyUpdated())
    }

    @Test
    fun `getPropertyManagerMostRecentlyUpdated returns the ownership date when it is later than the property manager date`() {
        val property = MockLandlordData.createPropertyOwnership(createdDate = Instant.parse("2025-03-01T00:00:00Z"))
        property.propertyManager = MockLandlordData.createPropertyManager(createdDate = Instant.parse("2025-02-01T00:00:00Z"))

        assertEquals(Instant.parse("2025-03-01T00:00:00Z"), property.getPropertyManagerMostRecentlyUpdated())
    }

    @Test
    fun `getPropertyManagerMostRecentlyUpdated returns the ownership date when there is no property manager`() {
        val property = MockLandlordData.createPropertyOwnership(createdDate = Instant.parse("2025-01-01T00:00:00Z"))

        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), property.getPropertyManagerMostRecentlyUpdated())
    }

    @Test
    fun `removeLandlord removes the given landlord and keeps the remaining owners`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        val coLandlord = MockLandlordData.createIndividualLandlord(name = "coLandlord")
        val property = MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(landlord, coLandlord))

        property.removeLandlord(landlord)

        assertFalse(property.landlords.contains(landlord))
        assertTrue(property.landlords.contains(coLandlord))
    }

    @Test
    fun `licenseType is PROVIDE_LATER when the landlord chose to provide licensing details later`() {
        val property =
            MockLandlordData.createPropertyOwnership(
                license = License(LicensingType.HMO_MANDATORY_LICENCE, "L1234"),
                licenseProvideLater = true,
            )

        assertEquals(LicensingType.PROVIDE_LATER, property.licenseType)
    }

    @Test
    fun `licenseType is the stored licence type when a licence is stored and details were not deferred`() {
        val property =
            MockLandlordData.createPropertyOwnership(
                license = License(LicensingType.SELECTIVE_LICENCE, "L1234"),
                licenseProvideLater = false,
            )

        assertEquals(LicensingType.SELECTIVE_LICENCE, property.licenseType)
    }

    @Test
    fun `licenseType is NO_LICENSING when no licence is stored and details were not deferred`() {
        val property =
            MockLandlordData.createPropertyOwnership(
                license = null,
                licenseProvideLater = false,
            )

        assertEquals(LicensingType.NO_LICENSING, property.licenseType)
    }

    @Test
    fun `provideLaterDeadline is the registration date plus the deadline period when occupied since registration`() {
        val registrationInstant = LocalDate.of(2025, 1, 15).atStartOfDay(DateTimeHelper.UK_ZONE).toInstant()
        val property =
            MockLandlordData.createOccupiedPropertyOwnership(
                createdDate = registrationInstant,
            )

        assertEquals(
            registrationInstant.atZone(DateTimeHelper.UK_ZONE).toLocalDate().plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong()),
            property.provideLaterDeadline,
        )
    }

    @Test
    fun `provideLaterDeadline is null when the property became occupied after registration`() {
        val property = MockLandlordData.createOccupiedPropertyOwnership(hasOccupancyBeenUpdated = true)

        assertNull(property.provideLaterDeadline)
    }

    @Test
    fun `provideLaterDeadline is null when the property is unoccupied`() {
        val property = MockLandlordData.createUnoccupiedPropertyOwnership()

        assertNull(property.provideLaterDeadline)
    }

    @Test
    fun `hasBeenOccupiedSinceRegistration is true when occupied and occupancy has not been changed`() {
        val property = MockLandlordData.createOccupiedPropertyOwnership()

        assertTrue(property.hasBeenOccupiedSinceRegistration)
    }

    @Test
    fun `hasBeenOccupiedSinceRegistration is false when occupied and occupancy has been changed`() {
        val property = MockLandlordData.createOccupiedPropertyOwnership(hasOccupancyBeenUpdated = true)

        assertFalse(property.hasBeenOccupiedSinceRegistration)
    }

    @Test
    fun `hasBeenOccupiedSinceRegistration is false when the property is unoccupied`() {
        val property = MockLandlordData.createPropertyOwnership()

        assertFalse(property.hasBeenOccupiedSinceRegistration)
    }

    @Test
    fun `deactivate marks the property inactive and sets the deactivation date`() {
        val property = MockLandlordData.createPropertyOwnership(isActive = true)

        property.deactivate(LocalDate.of(2004, 7, 7))

        assertFalse(property.isActive)
        assertEquals(LocalDate.of(2004, 7, 7), property.lastDeactivatedDate)
    }

    @Test
    fun `reactivate marks the property active and clears the deactivation date`() {
        val property = MockLandlordData.createPropertyOwnership(isActive = true)
        property.deactivate(LocalDate.of(2004, 7, 7))

        property.reactivate()

        assertTrue(property.isActive)
        assertNull(property.lastDeactivatedDate)
    }

    private fun <T : ModifiableAuditableEntity> T.withCreatedDate(createdDate: String): T =
        apply { ReflectionTestUtils.setField(this, "createdDate", Instant.parse(createdDate)) }
}
