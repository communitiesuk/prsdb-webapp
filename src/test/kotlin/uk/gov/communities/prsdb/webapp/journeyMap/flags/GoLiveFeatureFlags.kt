package uk.gov.communities.prsdb.webapp.journeyMap.flags

import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.INTERNATIONAL_ADDRESSES
import uk.gov.communities.prsdb.webapp.models.dataModels.FeatureFlagConfigModel

// Flags that are off in the base configuration but will be on when the service goes live
object GoLiveFeatureFlags {
    val names = setOf(ACTIVE_INACTIVE, INTERNATIONAL_ADDRESSES)

    fun apply(flags: List<FeatureFlagConfigModel>) = flags.map { if (it.name in names) it.copy(enabled = true) else it }
}
