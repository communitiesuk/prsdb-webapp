package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.database.repository.SystemOperatorRepository
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockSystemOperatorData.Companion.createSystemOperator

@ExtendWith(MockitoExtension::class)
class SystemOperatorServiceTests {
    @Mock
    private lateinit var systemOperatorRepository: SystemOperatorRepository

    @InjectMocks
    private lateinit var systemOperatorService: SystemOperatorService

    @Test
    fun `isSystemOperator returns true for a user who is a system operator`() {
        // Arrange
        whenever(systemOperatorRepository.findByBaseUser_Id(USER_ID)).thenReturn(createSystemOperator())

        // Act, Assert
        assertTrue(systemOperatorService.isSystemOperator(USER_ID))
    }

    @Test
    fun `isSystemOperator returns false for a user who is not a system operator`() {
        assertFalse(systemOperatorService.isSystemOperator(USER_ID))
    }

    companion object {
        private const val USER_ID = "user-id"
    }
}
