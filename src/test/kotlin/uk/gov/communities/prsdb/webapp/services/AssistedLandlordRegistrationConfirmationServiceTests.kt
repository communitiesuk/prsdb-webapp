package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpSession
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.ASSISTED_LANDLORD_ID

@ExtendWith(MockitoExtension::class)
class AssistedLandlordRegistrationConfirmationServiceTests {
    @Mock
    private lateinit var session: HttpSession

    private lateinit var service: AssistedLandlordRegistrationConfirmationService

    @Test
    fun `setLastLandlordRegisteredThisSession stores given id in session`() {
        // Arrange
        service = AssistedLandlordRegistrationConfirmationService(session)

        // Act
        service.setLastLandlordRegisteredThisSession(123L)

        // Assert
        verify(session).setAttribute(ASSISTED_LANDLORD_ID, 123L)
    }

    @Test
    fun `getLastLandlordRegisteredThisSession returns id in session`() {
        // Arrange
        whenever(session.getAttribute(ASSISTED_LANDLORD_ID)).thenReturn(123L)
        service = AssistedLandlordRegistrationConfirmationService(session)

        // Act, Assert
        assertEquals(123L, service.getLastLandlordRegisteredThisSession())
    }

    @Test
    fun `getLastLandlordRegisteredThisSession returns null when there's no id in session`() {
        // Arrange
        whenever(session.getAttribute(ASSISTED_LANDLORD_ID)).thenReturn(null)
        service = AssistedLandlordRegistrationConfirmationService(session)

        // Act, Assert
        assertNull(service.getLastLandlordRegisteredThisSession())
    }
}
