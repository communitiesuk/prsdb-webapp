package uk.gov.communities.prsdb.webapp.journeyMap.siteMap

import uk.gov.communities.prsdb.webapp.journeyMap.model.JourneyInfo

object SiteMap {
    const val NAME = "siteMap"
    const val TITLE = "Site map: landlord and public pages"

    fun mapTitle(journey: JourneyInfo) = if (journey.name == NAME) journey.title else "${journey.title} journey map"
}
