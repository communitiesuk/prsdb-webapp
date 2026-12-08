package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.OrgGovBodyMembersState
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.InternationalAddressTask
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService

@ExtendWith(MockitoExtension::class)
class SetStateForGovBodyMemberEditStepConfigTests {
    @Mock
    lateinit var mockState: OrgGovBodyMembersState

    @Mock
    lateinit var collectionKeyParameterService: CollectionKeyParameterService

    @Test
    fun `afterStepIsReached clears unfinished form data and sets the member being edited`() {
        // Arrange
        val stepConfig = SetStateForGovBodyMemberEditStepConfig(collectionKeyParameterService)
        val whoToProvideStep = mock<OrgGovBodyWhoToProvideStep>()
        val nameStep = mock<OrgGovBodyMemberNameStep>()
        val dobStep = mock<OrgGovBodyMemberDobStep>()
        val addressTask = mock<InternationalAddressTask>()
        whenever(collectionKeyParameterService.getParameterOrNull()).thenReturn(2)
        whenever(mockState.orgGovBodyWhoToProvideStep).thenReturn(whoToProvideStep)
        whenever(mockState.orgGovBodyMemberNameStep).thenReturn(nameStep)
        whenever(mockState.orgGovBodyMemberDobStep).thenReturn(dobStep)
        whenever(mockState.govBodyMemberAddressTask).thenReturn(addressTask)

        // Act
        stepConfig.afterStepIsReached(mockState)

        // Assert
        verify(whoToProvideStep).clearFormData()
        verify(nameStep).clearFormData()
        verify(dobStep).clearFormData()
        verify(addressTask).clearFormData()
        verify(mockState).editingGovBodyMemberId = 2
    }

    @Test
    fun `afterStepIsReached does not change state when there is no member to edit`() {
        // Arrange
        val stepConfig = SetStateForGovBodyMemberEditStepConfig(collectionKeyParameterService)
        whenever(collectionKeyParameterService.getParameterOrNull()).thenReturn(null)

        // Act
        stepConfig.afterStepIsReached(mockState)

        // Assert
        verifyNoInteractions(mockState)
    }
}
