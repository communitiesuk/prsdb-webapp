package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.EpcDetailState
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.EpcCertificateUrlProvider
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockEpcData
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class EpcSuperseededStepConfigTests {
    @Mock
    lateinit var mockEpcCertificateUrlProvider: EpcCertificateUrlProvider

    @Mock
    lateinit var mockState: EpcDetailState

    val routeSegment = EpcSuperseededStep.ROUTE_SEGMENT

    private fun setupStepConfig(): EpcSuperseededStepConfig {
        val stepConfig = EpcSuperseededStepConfig(mockEpcCertificateUrlProvider)
        stepConfig.urlPath = routeSegment
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }

    @Nested
    inner class AfterStepDataIsAdded {
        @Test
        fun `sets acceptedEpc to updatedEpcRetrievedByCertificateNumber`() {
            // Arrange
            val stepConfig = setupStepConfig()
            val updatedEpc = MockEpcData.createEpcDataModel()
            whenever(mockState.updatedEpcRetrievedByCertificateNumber).thenReturn(updatedEpc)

            // Act
            stepConfig.afterStepDataIsAdded(mockState)

            // Assert
            verify(mockState).acceptedEpc = updatedEpc
        }
    }

    @Nested
    inner class GetStepSpecificContent {
        private val supersededEpc = MockEpcData.createEpcDataModel(singleLineAddress = "1 Example Street, Example Town, EX1 1EX")
        private val latestEpc = MockEpcData.createEpcDataModel(singleLineAddress = "2 Example Street, Example Town, EX1 1EX")

        @Suppress("UNCHECKED_CAST")
        @Test
        fun `shows the superseded and latest EPC addresses on multiple lines`() {
            // Arrange
            whenever(mockState.epcRetrievedByCertificateNumber).thenReturn(supersededEpc)
            whenever(mockState.updatedEpcRetrievedByCertificateNumber).thenReturn(latestEpc)
            val mockFindYourEpcStep: FindYourEpcStep = mock()
            whenever(mockFindYourEpcStep.currentJourneyId).thenReturn("journey-id")
            whenever(mockState.findYourEpcStep).thenReturn(mockFindYourEpcStep)
            whenever(mockEpcCertificateUrlProvider.getEpcCertificateUrl(latestEpc.certificateNumber)).thenReturn("epc-url")

            // Act
            val content = setupStepConfig().getStepSpecificContent(mockState)

            // Assert
            val supersededAddressRow =
                (content["supersededEpcSummaryListRows"] as List<SummaryListRowViewModel>).single {
                    it.fieldHeading == "propertyCompliance.epcTask.epcSuperseded.supersededEpc.address"
                }
            val latestAddressRow =
                (content["latestEpcSummaryListRows"] as List<SummaryListRowViewModel>).single {
                    it.fieldHeading == "propertyCompliance.epcTask.epcSuperseded.latestEpc.address"
                }
            assertEquals(listOf("1 Example Street", "Example Town", "EX1 1EX"), supersededAddressRow.fieldValue)
            assertEquals(listOf("2 Example Street", "Example Town", "EX1 1EX"), latestAddressRow.fieldValue)
        }
    }
}
