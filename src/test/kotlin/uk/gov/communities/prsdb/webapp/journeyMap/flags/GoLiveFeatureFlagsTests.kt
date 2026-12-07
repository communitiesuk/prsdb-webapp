package uk.gov.communities.prsdb.webapp.journeyMap.flags

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.INTERNATIONAL_ADDRESSES
import uk.gov.communities.prsdb.webapp.models.dataModels.FeatureFlagConfigModel
import java.time.LocalDate
import kotlin.test.assertEquals

class GoLiveFeatureFlagsTests {
    private fun flag(
        name: String,
        enabled: Boolean,
    ) = FeatureFlagConfigModel(name, enabled, LocalDate.of(2027, 1, 1))

    @Test
    fun `flags that will be on at go-live are switched on and others are left as configured`() {
        val configured = listOf(flag(ACTIVE_INACTIVE, false), flag(INTERNATIONAL_ADDRESSES, false), flag("other", false))

        val result = GoLiveFeatureFlags.apply(configured)

        assertEquals(
            mapOf(ACTIVE_INACTIVE to true, INTERNATIONAL_ADDRESSES to true, "other" to false),
            result.associate { it.name to it.enabled },
        )
    }
}
