package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.verify
import org.springframework.mock.web.MockHttpSession
import uk.gov.communities.prsdb.webapp.constants.ASSISTED_LANDLORD_ID

class AssistedLandlordRegistrationConfirmationServiceTests {
    private val session = MockHttpSession()
    private val service = AssistedLandlordRegistrationConfirmationService(session)

    @Test
    fun `setLastLandlordRegisteredThisSession stores given id in session`() {
        service.setLastLandlordRegisteredThisSession(123L)

        verify(session).setAttribute(ASSISTED_LANDLORD_ID, 123L)
    }

    @Test
    fun `getLastLandlordRegisteredThisSession returns id in session`() {
        session.setAttribute(ASSISTED_LANDLORD_ID, 123L)

        assertEquals(123L, service.getLastLandlordRegisteredThisSession())
    }

    @Test
    fun `getLastLandlordRegisteredThisSession returns null when there's no id in session`() {
        assertEquals(123L, service.getLastLandlordRegisteredThisSession())
    }
}
