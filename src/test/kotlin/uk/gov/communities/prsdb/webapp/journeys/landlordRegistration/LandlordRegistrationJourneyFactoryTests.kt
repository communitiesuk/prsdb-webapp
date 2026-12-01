package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpSession
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.journeys.JourneyIdProvider
import uk.gov.communities.prsdb.webapp.journeys.JourneyStateService
import uk.gov.communities.prsdb.webapp.journeys.NoSuchJourneyException
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.EmailStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.IdentityVerifyingStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.LandlordTypeStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgNameStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.tasks.LandlordRegistrationTask
import java.security.Principal

class LandlordRegistrationJourneyFactoryTests {
    private val task: LandlordRegistrationTask = mock()
    private val state: LandlordRegistrationJourneyState = mock()
    private val factory = LandlordRegistrationJourneyFactory({ state })
    private val operator = Principal { "operator" }

    @Test
    fun `only explicit assisted journey initialization marks the journey as assisted`() {
        whenever(state.landlordRegistrationTask).thenReturn(task)
        whenever(state.initializeState(operator)).thenReturn("journeyId")

        assertEquals("journeyId", factory.initializeJourneyState(operator))
        verify(task, never()).isAssistedRegistration = true

        assertEquals("journeyId", factory.initializeJourneyState(operator, isAssistedJourney = true))
        verify(task).setJourneyId("journeyId")
        verify(task).isAssistedRegistration = true
    }

    @Test
    fun `assisted journey initialization writes the flag to the new journey even though there's no journey id in the request`() {
        val session = MockHttpSession()
        val provider = mock<JourneyIdProvider>()
        val task =
            LandlordRegistrationTask(
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                mock(),
                JourneyStateService(session, provider, mock()),
                mock(),
            )
        val factory =
            LandlordRegistrationJourneyFactory { LandlordRegistrationJourney(task, mock(), JourneyStateService(session, provider, mock())) }

        assertThrows<NoSuchJourneyException> { task.isAssistedRegistration = true }

        val journeyId = factory.initializeJourneyState(operator, isAssistedJourney = true)

        assertTrue(task.isAssistedRegistration)
        val reloadedService = JourneyStateService(session, provider, mock())
        reloadedService.setJourneyId(journeyId)
        assertEquals("true", reloadedService.getValue("isAssistedRegistration"))
    }

    @Test
    fun `non-assisted journeys cannot be replayed on assisted routes`() {
        whenever(state.landlordRegistrationTask).thenReturn(task)
        whenever(task.isAssistedRegistration).thenReturn(false)
        assertThrows<ResponseStatusException> { factory.createJourneySteps(isAssistedRegistration = true) }
    }

    @Test
    fun `assisted journeys cannot be replayed on non-assisted routes`() {
        whenever(state.landlordRegistrationTask).thenReturn(task)
        whenever(task.isAssistedRegistration).thenReturn(true)
        assertThrows<ResponseStatusException> { factory.createJourneySteps(isAssistedRegistration = false) }
    }

    @Test
    fun `assisted cya journeys reject identity verification landlord type and organisation edits`() {
        whenever(task.isAssistedRegistration).thenReturn(true)
        listOf(
            EmailStep.ROUTE_SEGMENT,
            IdentityVerifyingStep.ROUTE_SEGMENT,
            LandlordTypeStep.ROUTE_SEGMENT,
            OrgNameStep.ROUTE_SEGMENT,
        ).forEach {
            val exception = assertThrows<ResponseStatusException> { LandlordRegistrationTask.checkYourAnswersJourneyMap(task, it) }
            assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        }
    }
}
