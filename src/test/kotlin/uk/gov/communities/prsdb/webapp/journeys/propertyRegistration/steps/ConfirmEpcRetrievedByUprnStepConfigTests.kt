package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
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

    @Mock
    lateinit var mockFeatureFlagManager: FeatureFlagManager

    private val epc = MockEpcData.createEpcDataModel(singleLineAddress = "1 Example Street, Example Town, EX1 1EX")

    private val routeSegment = ConfirmEpcRetrievedByUprnStep.ROUTE_SEGMENT

    private fun setupStepConfig(): ConfirmEpcRetrievedByUprnStepConfig {
        val stepConfig = ConfirmEpcRetrievedByUprnStepConfig(mockEpcCertificateUrlProvider, mockFeatureFlagManager)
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
        // Arrange
        // TODO PDJB-2006: Remove this stub when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        whenever(mockFeatureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)).thenReturn(true)

        // Act
        val addressRow = getAddressRow()

        // Assert
        assertEquals(listOf("1 Example Street", "Example Town", "EX1 1EX"), addressRow.fieldValue)
    }

    // TODO PDJB-2006: Delete this nested class when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    @Nested
    inner class PropertyRegistrationPhaseThreeDisabled {
        @BeforeEach
        fun setUp() {
            whenever(mockFeatureFlagManager.checkFeature(PROPERTY_REGISTRATION_PHASE_THREE)).thenReturn(false)
        }

        @Test
        fun `getStepSpecificContent shows the EPC address on one line`() {
            // Act
            val addressRow = getAddressRow()

            // Assert
            assertEquals("1 Example Street, Example Town, EX1 1EX", addressRow.fieldValue)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun getAddressRow(): SummaryListRowViewModel {
        whenever(mockEpcCertificateUrlProvider.getEpcCertificateUrl(epc.certificateNumber)).thenReturn("epc-url")
        val stepConfig = setupStepConfig()
        stepConfig.usingEpc { epc }
        val content = stepConfig.getStepSpecificContent(mockState)!!
        return (content["summaryListRows"] as List<SummaryListRowViewModel>).first()
    }
}
