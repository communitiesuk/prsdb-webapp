package uk.gov.communities.prsdb.webapp.models.dataModels

import org.junit.jupiter.api.Test
import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.constants.PROVIDE_LATER_DEADLINE_DAYS
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.testHelpers.builders.PropertyComplianceBuilder
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPropertyComplianceData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPropertyComplianceData.Companion.createComplianceStatus
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutstandingActionsDataModelTests {
    private fun fromPropertyOwnership(propertyOwnership: PropertyOwnership) =
        OutstandingActionsDataModel.fromPropertyOwnership(
            propertyOwnership,
            complianceStatus = propertyOwnership.propertyCompliance?.let { createComplianceStatus(it) },
        )

    @Test
    fun `fromPropertyOwnership shows licensing and tenancy actions for an occupied property with both provided later`() {
        val propertyOwnership =
            MockLandlordData.createOccupiedPropertyOwnership(licenseProvideLater = true, tenancyProvideLater = true)

        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        assertTrue(dataModel.shouldShowLicensingAction)
        assertTrue(dataModel.shouldShowTenancyAction)
        assertTrue(dataModel.hasPropertyDetailsAction)
        assertTrue(dataModel.shouldShowOnOutstandingActionsPage)
    }

    @Test
    fun `fromPropertyOwnership does not show a licensing action for an unoccupied property with licensing provided later`() {
        val propertyOwnership = MockLandlordData.createUnoccupiedPropertyOwnership(licenseProvideLater = true)

        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        assertFalse(dataModel.shouldShowLicensingAction)
        assertFalse(dataModel.shouldShowTenancyAction)
        assertFalse(dataModel.shouldShowOnOutstandingActionsPage)
    }

    @Test
    fun `fromPropertyOwnership does not show an unoccupied property with an expired certificate`() {
        // Arrange
        val propertyOwnership = MockLandlordData.createUnoccupiedPropertyOwnership()
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withPropertyOwnership(propertyOwnership)
                .withHasGasSupply()
                .withExpiredGasSafetyCert()
                .build()
        ReflectionTestUtils.setField(propertyOwnership, "propertyCompliance", propertyCompliance)

        // Act
        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        // Assert
        assertTrue(dataModel.complianceStatus!!.shouldShowOnComplianceActionsPage)
        assertFalse(dataModel.shouldShowOnOutstandingActionsPage)
    }

    @Test
    fun `fromPropertyOwnership has no compliance status when the property has no compliance record`() {
        val propertyOwnership = MockLandlordData.createOccupiedPropertyOwnership(tenancyProvideLater = true)

        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        assertNull(dataModel.complianceStatus)
        assertTrue(dataModel.shouldShowOnOutstandingActionsPage)
    }

    @Test
    fun `fromPropertyOwnership shows the property when only compliance actions are outstanding`() {
        // Arrange
        val propertyOwnership = MockLandlordData.createOccupiedPropertyOwnership()
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withPropertyOwnership(propertyOwnership)
                .withHasGasSupply()
                .withGasSafetyCertProvideLater()
                .build()
        ReflectionTestUtils.setField(propertyOwnership, "propertyCompliance", propertyCompliance)

        // Act
        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        // Assert
        assertNotNull(dataModel.complianceStatus)
        assertFalse(dataModel.hasPropertyDetailsAction)
        assertTrue(dataModel.shouldShowOnOutstandingActionsPage)
    }

    @Test
    fun `fromPropertyOwnership does not show the property when nothing is outstanding`() {
        val propertyOwnership = MockLandlordData.createOccupiedPropertyOwnership()
        MockPropertyComplianceData.createPropertyComplianceForOwnership(propertyOwnership)

        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        assertFalse(dataModel.shouldShowOnOutstandingActionsPage)
    }

    @Test
    fun `fromPropertyOwnership anchors the provide-later deadline to the registration date when occupied since registration`() {
        val registrationInstant = LocalDate.of(2025, 3, 1).atStartOfDay(DateTimeHelper.UK_ZONE).toInstant()
        val propertyOwnership =
            MockLandlordData.createOccupiedPropertyOwnership(
                createdDate = registrationInstant,
                licenseProvideLater = true,
            )

        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        assertEquals(
            registrationInstant.atZone(DateTimeHelper.UK_ZONE).toLocalDate().plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong()),
            dataModel.provideLaterDeadline,
        )
    }

    @Test
    fun `fromPropertyOwnership has no provide-later deadline when the property became occupied after registration`() {
        val propertyOwnership =
            MockLandlordData.createOccupiedPropertyOwnership(
                hasOccupancyBeenUpdated = true,
                licenseProvideLater = true,
            )

        val dataModel =
            fromPropertyOwnership(propertyOwnership)

        assertTrue(dataModel.shouldShowLicensingAction)
        assertNull(dataModel.provideLaterDeadline)
    }
}
