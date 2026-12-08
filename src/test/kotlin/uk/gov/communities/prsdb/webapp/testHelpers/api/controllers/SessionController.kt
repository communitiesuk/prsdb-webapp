package uk.gov.communities.prsdb.webapp.testHelpers.api.controllers

import jakarta.servlet.http.HttpSession
import kotlinx.serialization.json.Json
import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbRestController
import uk.gov.communities.prsdb.webapp.journeys.JourneyMetadata
import uk.gov.communities.prsdb.webapp.journeys.JourneyMetadataStore
import uk.gov.communities.prsdb.webapp.journeys.JourneyStateService
import uk.gov.communities.prsdb.webapp.services.LettingAgentSessionService
import uk.gov.communities.prsdb.webapp.services.LocalCouncilInvitationService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordInvitationService
import uk.gov.communities.prsdb.webapp.testHelpers.api.requestModels.SetJourneyStateRequestModel
import uk.gov.communities.prsdb.webapp.testHelpers.api.requestModels.StoreInvitationTokenRequestModel
import uk.gov.communities.prsdb.webapp.testHelpers.api.requestModels.StoreLettingAgentJourneyTokenRequestModel

@Profile("local")
@PrsdbRestController
@RequestMapping("/local")
class SessionController(
    private val session: HttpSession,
    private val localCouncilInvitationService: LocalCouncilInvitationService,
    private val lettingAgentSessionService: LettingAgentSessionService,
    private val organisationalInvitationService: OrganisationalLandlordInvitationService,
) {
    @PostMapping("/$SET_JOURNEY_STATE_PATH_SEGMENT", consumes = ["application/json"])
    fun setJourneyState(
        @RequestBody requestBody: SetJourneyStateRequestModel,
    ) {
        val keyToUse = "test-journey-key"
        session.setAttribute(
            "journeyStateKeyStore",
            Json.encodeToString(
                JourneyMetadataStore(mapOf(requestBody.journeyId to JourneyMetadata.createNew(requestBody.journeyId))),
            ),
        )
        val state = requestBody.getJourneyState()
        session.setAttribute(JourneyStateService.sessionKey(requestBody.journeyId), state)
    }

    @PostMapping("/$STORE_INVITATION_TOKEN_PATH_SEGMENT", consumes = ["application/json"])
    fun storeInvitationToken(
        @RequestBody requestBody: StoreInvitationTokenRequestModel,
    ) {
        localCouncilInvitationService.storeTokenInSession(requestBody.token)
    }

    @PostMapping("/$STORE_LETTING_AGENT_ACCESS_PATH_SEGMENT", consumes = ["application/json"])
    fun storeLettingAgentAccess(
        @RequestBody requestBody: StoreInvitationTokenRequestModel,
    ) {
        lettingAgentSessionService.addAuthorisedTokenAndChangeSessionId(requestBody.token)
    }

    @PostMapping("/$STORE_LETTING_AGENT_JOURNEY_TOKEN_PATH_SEGMENT", consumes = ["application/json"])
    fun storeLettingAgentJourneyToken(
        @RequestBody requestBody: StoreLettingAgentJourneyTokenRequestModel,
    ) {
        lettingAgentSessionService.addJourneyIdInvitationTokenPairToSession(requestBody.journeyId, requestBody.token)
    }

    @PostMapping("/$STORE_ORGANISATIONAL_JOURNEY_TOKEN_PATH_SEGMENT", consumes = ["application/json"])
    fun storeOrganisationalJourneyToken(
        @RequestBody requestBody: StoreLettingAgentJourneyTokenRequestModel,
    ) {
        organisationalInvitationService.addJourneyIdInvitationTokenPairToSession(requestBody.journeyId, requestBody.token)
    }

    companion object {
        const val SET_JOURNEY_DATA_PATH_SEGMENT = "set-journey-data"
        const val SET_JOURNEY_STATE_PATH_SEGMENT = "set-journey-state"
        const val SET_JOURNEY_DATA_ROUTE = "local/$SET_JOURNEY_DATA_PATH_SEGMENT"
        const val SET_JOURNEY_STATE_ROUTE = "local/$SET_JOURNEY_STATE_PATH_SEGMENT"

        const val STORE_INVITATION_TOKEN_PATH_SEGMENT = "store-token"
        const val STORE_INVITATION_TOKEN_ROUTE = "local/$STORE_INVITATION_TOKEN_PATH_SEGMENT"

        const val STORE_LETTING_AGENT_ACCESS_PATH_SEGMENT = "store-letting-agent-access"
        const val STORE_LETTING_AGENT_ACCESS_ROUTE = "local/$STORE_LETTING_AGENT_ACCESS_PATH_SEGMENT"

        const val STORE_LETTING_AGENT_JOURNEY_TOKEN_PATH_SEGMENT = "store-letting-agent-journey-token"
        const val STORE_LETTING_AGENT_JOURNEY_TOKEN_ROUTE = "local/$STORE_LETTING_AGENT_JOURNEY_TOKEN_PATH_SEGMENT"

        const val STORE_ORGANISATIONAL_JOURNEY_TOKEN_PATH_SEGMENT = "store-organisational-journey-token"
        const val STORE_ORGANISATIONAL_JOURNEY_TOKEN_ROUTE = "local/$STORE_ORGANISATIONAL_JOURNEY_TOKEN_PATH_SEGMENT"
    }
}
