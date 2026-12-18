package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.update.freeholders

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.exceptions.UpdateConflictException
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.UnrecoverableJourneyStateException
import uk.gov.communities.prsdb.webapp.models.dataModels.FreeholderDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.FreeholdersUpdatedLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.AssociatedPartyNotificationService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.PropertyUpdateEmailService
import uk.gov.communities.prsdb.webapp.services.PropertyUpdateLetterDetails
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.Instant

@ExtendWith(MockitoExtension::class)
class CompleteFreeholdersUpdateStepConfigTests {
    @Mock
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @Mock
    private lateinit var associatedPartyNotificationService: AssociatedPartyNotificationService

    @Mock
    private lateinit var propertyUpdateEmailService: PropertyUpdateEmailService

    @Mock
    private lateinit var journeyState: UpdateFreeholdersJourneyState

    private val propertyId = 123L
    private val lastModifiedDate = Instant.parse("2025-01-01T00:00:00Z")
    private val freeholder = FreeholderDataModel(detailsKnown = true, name = "New Freeholder", email = "freeholder@example.com")

    @Test
    fun `afterStepIsReached emails the landlords even when no freeholders are added`() {
        // Arrange
        whenever(journeyState.propertyId).thenReturn(propertyId)
        whenever(journeyState.lastModifiedDate).thenReturn(lastModifiedDate.toString())
        whenever(journeyState.freeholdersMap).thenReturn(mapOf(1 to freeholder))
        whenever(propertyOwnershipService.updateFreeholders(propertyId, listOf(freeholder), lastModifiedDate))
            .thenReturn(emptyList())
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )

        // Act
        stepConfig.afterStepIsReached(journeyState)

        // Assert
        verify(propertyOwnershipService).updateFreeholders(propertyId, listOf(freeholder), lastModifiedDate)
        verify(propertyOwnershipService, never()).getPropertyOwnership(any())
        verifyNoInteractions(associatedPartyNotificationService)
        verify(propertyUpdateEmailService).sendUpdateEmails(eq(propertyId), eq(listOf("The freeholders")), any())
    }

    @Test
    fun `afterStepIsReached sends a property update summary when the freeholder journey is completed`() {
        // Arrange
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = propertyId)
        whenever(journeyState.propertyId).thenReturn(propertyId)
        whenever(journeyState.lastModifiedDate).thenReturn(lastModifiedDate.toString())
        whenever(journeyState.freeholdersMap).thenReturn(mapOf(1 to freeholder))
        whenever(propertyOwnershipService.updateFreeholders(propertyId, listOf(freeholder), lastModifiedDate))
            .thenReturn(listOf(freeholder))
        whenever(propertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )

        // Act
        stepConfig.afterStepIsReached(journeyState)

        // Assert
        verify(propertyUpdateEmailService).sendUpdateEmails(eq(propertyId), eq(listOf("The freeholders")), any())
    }

    @Test
    fun `afterStepIsReached sends ADS landlords a freeholders updated letter listing the submitted freeholders`() {
        // Arrange
        whenever(journeyState.propertyId).thenReturn(propertyId)
        whenever(journeyState.lastModifiedDate).thenReturn(lastModifiedDate.toString())
        whenever(journeyState.freeholdersMap).thenReturn(mapOf(1 to freeholder))
        whenever(propertyOwnershipService.updateFreeholders(propertyId, listOf(freeholder), lastModifiedDate))
            .thenReturn(emptyList())
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )

        // Act
        stepConfig.afterStepIsReached(journeyState)

        // Assert
        val builderCaptor = argumentCaptor<(PropertyUpdateLetterDetails) -> LetterTemplateModel>()
        verify(propertyUpdateEmailService).sendUpdateEmails(eq(propertyId), eq(listOf("The freeholders")), builderCaptor.capture())
        val details = PropertyUpdateLetterDetails("Kim Chi", PropertyUpdater.JOINT_LANDLORD, "1 Street\nTown", "P-XXXX-XXXX")
        assertEquals(
            FreeholdersUpdatedLetter("Kim Chi", PropertyUpdater.JOINT_LANDLORD, "1 Street\nTown", "P-XXXX-XXXX", listOf(freeholder)),
            builderCaptor.firstValue(details),
        )
    }

    @Test
    fun `afterStepIsReached notifies each added freeholder, continuing if a notification fails`() {
        // Arrange
        val otherFreeholder = FreeholderDataModel(detailsKnown = true, name = "Other Freeholder", email = "other@example.com")
        val propertyOwnership = MockLandlordData.createPropertyOwnership(id = propertyId)
        whenever(journeyState.propertyId).thenReturn(propertyId)
        whenever(journeyState.lastModifiedDate).thenReturn(lastModifiedDate.toString())
        whenever(journeyState.freeholdersMap).thenReturn(mapOf(1 to freeholder, 2 to otherFreeholder))
        whenever(propertyOwnershipService.updateFreeholders(propertyId, listOf(freeholder, otherFreeholder), lastModifiedDate))
            .thenReturn(listOf(freeholder, otherFreeholder))
        whenever(propertyOwnershipService.getPropertyOwnership(propertyId)).thenReturn(propertyOwnership)
        whenever(associatedPartyNotificationService.sendNotificationToFreeholderAddedToProperty(freeholder, propertyOwnership))
            .thenThrow(RuntimeException("Notify failed"))
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )

        // Act
        stepConfig.afterStepIsReached(journeyState)

        // Assert
        verify(associatedPartyNotificationService).sendNotificationToFreeholderAddedToProperty(freeholder, propertyOwnership)
        verify(associatedPartyNotificationService).sendNotificationToFreeholderAddedToProperty(otherFreeholder, propertyOwnership)
    }

    @Test
    fun `afterStepIsReached throws when the freeholders list is missing`() {
        // Arrange
        whenever(journeyState.freeholdersMap).thenReturn(null)
        whenever(journeyState.journeyId).thenReturn("journey-id")
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )

        // Act & Assert
        assertThrows(UnrecoverableJourneyStateException::class.java) {
            stepConfig.afterStepIsReached(journeyState)
        }
        verifyNoInteractions(propertyOwnershipService)
    }

    @Test
    fun `afterStepIsReached deletes the journey and rethrows when there is an update conflict`() {
        // Arrange
        whenever(journeyState.propertyId).thenReturn(propertyId)
        whenever(journeyState.lastModifiedDate).thenReturn(lastModifiedDate.toString())
        whenever(journeyState.freeholdersMap).thenReturn(mapOf(1 to freeholder))
        doThrow(UpdateConflictException("Conflict"))
            .whenever(propertyOwnershipService)
            .updateFreeholders(propertyId, listOf(freeholder), lastModifiedDate)
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )

        // Act & Assert
        assertThrows(UpdateConflictException::class.java) {
            stepConfig.afterStepIsReached(journeyState)
        }
        verify(journeyState).deleteJourney()
        verifyNoInteractions(associatedPartyNotificationService)
        verifyNoInteractions(propertyUpdateEmailService)
    }

    @Test
    fun `resolveNextDestination deletes the journey and returns the default destination`() {
        // Arrange
        val stepConfig =
            CompleteFreeholdersUpdateStepConfig(
                propertyOwnershipService,
                associatedPartyNotificationService,
                propertyUpdateEmailService,
            )
        val defaultDestination = Destination.ExternalUrl("/landlord/property-details/1#people-responsible")

        // Act
        val result = stepConfig.resolveNextDestination(journeyState, defaultDestination)

        // Assert
        verify(journeyState).deleteJourney()
        assertEquals(defaultDestination, result)
    }
}
