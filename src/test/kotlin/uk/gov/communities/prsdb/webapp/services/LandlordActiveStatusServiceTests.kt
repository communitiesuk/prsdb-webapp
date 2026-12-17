package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.LocalDate

@ExtendWith(MockitoExtension::class)
class LandlordActiveStatusServiceTests {
    @Mock
    private lateinit var userToLandlordService: UserToLandlordService

    @InjectMocks
    private lateinit var landlordActiveStatusService: LandlordActiveStatusService

    @Test
    fun `isLandlordInactive returns true for an inactive landlord`() {
        val landlord = MockLandlordData.createIndividualLandlord().apply { deactivate(ORIGINAL_DATE) }

        assertTrue(landlordActiveStatusService.isLandlordInactive(landlord))
    }

    @Test
    fun `isLandlordInactive returns false for an active landlord`() {
        assertFalse(landlordActiveStatusService.isLandlordInactive(MockLandlordData.createIndividualLandlord()))
    }

    @Test
    fun `isCurrentLandlordInactive returns true when the current landlord is inactive`() {
        val landlord = MockLandlordData.createIndividualLandlord().apply { deactivate(ORIGINAL_DATE) }
        whenever(userToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(landlord)

        assertTrue(landlordActiveStatusService.isCurrentLandlordInactive())
    }

    @Test
    fun `isCurrentLandlordInactive returns false when the user has no landlord`() {
        whenever(userToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)

        assertFalse(landlordActiveStatusService.isCurrentLandlordInactive())
    }

    companion object {
        private val ORIGINAL_DATE = LocalDate.of(2026, 1, 1)
    }
}
