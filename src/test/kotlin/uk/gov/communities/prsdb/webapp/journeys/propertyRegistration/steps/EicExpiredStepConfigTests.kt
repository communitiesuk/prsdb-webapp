package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.ElectricalSafetyDetailState
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator

@ExtendWith(MockitoExtension::class)
class EicExpiredStepConfigTests {
    @Mock
    lateinit var mockState: ElectricalSafetyDetailState

    @Mock
    lateinit var mockEicIssueDateStep: EicIssueDateStep

    @Test
    fun `getStepSpecificContent uses the EIC issue date and links back to the EIC issue date step`() {
        val stepConfig = setupStepConfig()
        val issueDate = LocalDate(2020, 1, 1)
        whenever(mockState.getEicIssueDateIfReachable()).thenReturn(issueDate)
        whenever(mockState.eicIssueDateStep).thenReturn(mockEicIssueDateStep)
        whenever(mockEicIssueDateStep.isStepReachable).thenReturn(true)
        whenever(mockEicIssueDateStep.urlPath).thenReturn(EicIssueDateStep.ROUTE_SEGMENT)
        whenever(mockState.journeyId).thenReturn("test-journey-id")
        whenever(mockState.isOccupied).thenReturn(false)

        val content = stepConfig.getStepSpecificContent(mockState)

        assertEquals(issueDate.toJavaLocalDate(), content["issueDate"])
        assertEquals(true, (content["changeIssueDateUrl"] as String).contains(EicIssueDateStep.ROUTE_SEGMENT))
    }

    @Test
    fun `chooseTemplate returns the occupied need different certificate template`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.isOccupied).thenReturn(true)

        assertEquals("forms/eicNeedDifferentCertificateForOccupiedProperty", stepConfig.chooseTemplate(mockState))
    }

    @Test
    fun `chooseTemplate returns the unoccupied need different certificate template`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.isOccupied).thenReturn(false)

        assertEquals("forms/eicNeedDifferentCertificateForUnoccupiedProperty", stepConfig.chooseTemplate(mockState))
    }

    private fun setupStepConfig(): EicExpiredStepConfig {
        val stepConfig = EicExpiredStepConfig()
        stepConfig.urlPath = EicExpiredStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }
}
