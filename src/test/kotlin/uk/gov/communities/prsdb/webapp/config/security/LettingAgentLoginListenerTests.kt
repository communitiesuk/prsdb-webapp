package uk.gov.communities.prsdb.webapp.config.security

import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.authentication.event.AuthenticationSuccessEvent
import uk.gov.communities.prsdb.webapp.services.LettingAgentSessionService

class LettingAgentLoginListenerTests {
    private val lettingAgentSessionService: LettingAgentSessionService = mock()
    private val listener = LettingAgentLoginListener(lettingAgentSessionService)

    @Test
    fun `signing in clears any letting agent access from the session`() {
        // Arrange
        val event = AuthenticationSuccessEvent(TestingAuthenticationToken("user-id", null))

        // Act
        listener.onApplicationEvent(event)

        // Assert
        verify(lettingAgentSessionService).clearAuthorisedTokens()
    }
}
