package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.context.ApplicationListener
import org.springframework.security.authentication.event.AuthenticationSuccessEvent
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import uk.gov.communities.prsdb.webapp.services.LettingAgentSessionService

// Session fixation protection carries session attributes over to the new session on sign in,
// so without this a signed-in user could keep letting agent access unlocked earlier in the same browser.
@PrsdbWebComponent
class LettingAgentLoginListener(
    private val lettingAgentSessionService: LettingAgentSessionService,
) : ApplicationListener<AuthenticationSuccessEvent> {
    override fun onApplicationEvent(event: AuthenticationSuccessEvent) {
        lettingAgentSessionService.clearAuthorisedTokens()
    }
}
