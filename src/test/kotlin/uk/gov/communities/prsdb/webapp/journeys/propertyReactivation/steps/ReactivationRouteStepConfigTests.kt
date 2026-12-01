package uk.gov.communities.prsdb.webapp.journeys.propertyReactivation.steps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.propertyReactivation.PropertyReactivationJourneyState
import uk.gov.communities.prsdb.webapp.services.PropertyReactivationService

@ExtendWith(MockitoExtension::class)
class ReactivationRouteStepConfigTests {
    @Mock
    private lateinit var mockPropertyReactivationService: PropertyReactivationService

    @Mock
    private lateinit var mockState: PropertyReactivationJourneyState

    private lateinit var stepConfig: ReactivationRouteStepConfig

    private val propertyOwnershipId = 123L

    @BeforeEach
    fun setUp() {
        stepConfig = ReactivationRouteStepConfig(mockPropertyReactivationService)
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `afterStepIsReached stores whether a payment is required`(isPaymentRequired: Boolean) {
        // Arrange
        whenever(mockState.propertyOwnershipId).thenReturn(propertyOwnershipId)
        whenever(mockPropertyReactivationService.isPaymentRequired(propertyOwnershipId)).thenReturn(isPaymentRequired)

        // Act
        stepConfig.afterStepIsReached(mockState)

        // Assert
        verify(mockState).isPaymentRequired = isPaymentRequired
    }

    @Test
    fun `mode returns PAYMENT_REQUIRED when a payment is required`() {
        whenever(mockState.isPaymentRequired).thenReturn(true)

        assertEquals(ReactivationRouteMode.PAYMENT_REQUIRED, stepConfig.mode(mockState))
    }

    @Test
    fun `mode returns FREE when no payment is required`() {
        whenever(mockState.isPaymentRequired).thenReturn(false)

        assertEquals(ReactivationRouteMode.FREE, stepConfig.mode(mockState))
    }

    @Test
    fun `mode returns null when the step has not been reached`() {
        whenever(mockState.isPaymentRequired).thenReturn(null)

        assertNull(stepConfig.mode(mockState))
    }
}
