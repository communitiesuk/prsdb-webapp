package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyDetailState
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator

@ExtendWith(MockitoExtension::class)
class GasCertExpiredStepConfigTests {
    @Mock
    lateinit var mockState: GasSafetyDetailState

    @Test
    fun `chooseTemplate returns the occupied template when the property is occupied`() {
        // Arrange
        val stepConfig = setupStepConfig()
        whenever(mockState.isOccupied).thenReturn(true)

        // Act
        val result = stepConfig.chooseTemplate(mockState)

        // Assert
        assertEquals("forms/gasSafetyCertificateExpiredForOccupiedProperty", result)
    }

    @Test
    fun `chooseTemplate returns the unoccupied template when the property is unoccupied`() {
        // Arrange
        val stepConfig = setupStepConfig()
        whenever(mockState.isOccupied).thenReturn(false)

        // Act
        val result = stepConfig.chooseTemplate(mockState)

        // Assert
        assertEquals("forms/gasSafetyCertificateExpiredForUnoccupiedProperty", result)
    }

    private fun setupStepConfig(): GasCertExpiredStepConfig {
        val stepConfig = GasCertExpiredStepConfig()
        stepConfig.urlPath = GasCertExpiredStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }
}
