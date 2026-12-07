package uk.gov.communities.prsdb.webapp.journeys

abstract class AbstractPropertyOwnershipUpdateJourneyState(
    journeyStateService: JourneyStateService,
    updateJourneyName: String,
) : AbstractRecordUpdateJourneyState(journeyStateService, updateJourneyName, "property")
