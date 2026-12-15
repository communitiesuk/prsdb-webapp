package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.EpcDetailState
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.EpcCertificateUrlProvider
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockEpcData
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class ConfirmEpcRetrievedByUprnStepConfigTests {
    @Mock
    lateinit var mockEpcCertificateUrlProvider: EpcCertificateUrlProvider

    @Mock
    lateinit var mockState: EpcDetailState

    private val epc = MockEpcData.createEpcDataModel(singleLineAddress = "1 Example Street, Example Town, EX1 1EX")

    private val routeSegment = ConfirmEpcRetrievedByUprnStep.ROUTE_SEGMENT

    private fun setupStepConfig(): ConfirmEpcRetrievedByUprnStepConfig {
        val stepConfig = ConfirmEpcRetrievedByUprnStepConfig(mockEpcCertificateUrlProvider)
        stepConfig.urlPath = routeSegment
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }

    @Test
    fun `afterStepIsReached clears step data and resets flag when epcRetrievedByUprnUpdatedSinceUserReview is true`() {
        // Arrange
        val stepConfig = setupStepConfig()
        whenever(mockState.epcRetrievedByUprnUpdatedSinceUserReview).thenReturn(true)

        // Act
        stepConfig.afterStepIsReached(mockState)

        // Assert
        verify(mockState).clearStepData(routeSegment)
        verify(mockState).epcRetrievedByUprnUpdatedSinceUserReview = false
        verify(mockState).markAnswersChanged()
    }

    @Test
    fun `afterStepIsReached does not clear step data when epcRetrievedByUprnUpdatedSinceUserReview is false`() {
        // Arrange
        val stepConfig = setupStepConfig()
        whenever(mockState.epcRetrievedByUprnUpdatedSinceUserReview).thenReturn(false)

        // Act
        stepConfig.afterStepIsReached(mockState)

        // Assert
        verify(mockState, never()).clearStepData(routeSegment)
        verify(mockState, never()).markAnswersChanged()
    }

    @Test
    fun `afterStepIsReached does not clear step data when epcRetrievedByUprnUpdatedSinceUserReview is null`() {
        // Arrange
        val stepConfig = setupStepConfig()
        whenever(mockState.epcRetrievedByUprnUpdatedSinceUserReview).thenReturn(null)

        // Act
        stepConfig.afterStepIsReached(mockState)

        // Assert
        verify(mockState, never()).clearStepData(routeSegment)
    }

    @Test
    fun `getStepSpecificContent shows the EPC address on multiple lines`() {
        // Act
        val addressRow = getAddressRow()

        // Assert
        assertEquals(listOf("1 Example Street", "Example Town", "EX1 1EX"), addressRow.fieldValue)
    }

    @Suppress("UNCHECKED_CAST")
    private fun getAddressRow(): SummaryListRowViewModel {
        whenever(mockEpcCertificateUrlProvider.getEpcCertificateUrl(epc.certificateNumber)).thenReturn("epc-url")
        val stepConfig = setupStepConfig()
        stepConfig.usingEpc { epc }
        val content = stepConfig.getStepSpecificContent(mockState)!!
        return (content["summaryListRows"] as List<SummaryListRowViewModel>).single {
            it.fieldHeading == "propertyCompliance.epcTask.confirmEpcDetailsFromUprn.summaryList.address.heading"
        }
    }
}
