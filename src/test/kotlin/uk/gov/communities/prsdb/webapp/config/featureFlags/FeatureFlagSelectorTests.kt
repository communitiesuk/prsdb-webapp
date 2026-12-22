package uk.gov.communities.prsdb.webapp.config.featureFlags

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FeatureFlagSelectorTests {
    private val enabledSelector = object : EnabledFeatureFlagSelector() {}
    private val disabledSelector = object : DisabledFeatureFlagSelector() {}

    @Test
    fun `EnabledFeatureFlagSelector ifEnabled executes the action`() {
        var actionExecuted = false

        enabledSelector.ifEnabled { actionExecuted = true }

        assertTrue(actionExecuted)
    }

    @Test
    fun `EnabledFeatureFlagSelector ifDisabled does not execute the action`() {
        var actionExecuted = false

        enabledSelector.ifDisabled { actionExecuted = true }

        assertFalse(actionExecuted)
    }

    @Test
    fun `EnabledFeatureFlagSelector ifEnabledOrElse returns the enabled branch`() {
        assertEquals(
            "on",
            enabledSelector.ifEnabledOrElse {
                ifEnabled { "on" }
                ifDisabled { "off" }
            },
        )
    }

    @Test
    fun `DisabledFeatureFlagSelector ifEnabled does not execute the action`() {
        var actionExecuted = false

        disabledSelector.ifEnabled { actionExecuted = true }

        assertFalse(actionExecuted)
    }

    @Test
    fun `DisabledFeatureFlagSelector ifDisabled executes the action`() {
        var actionExecuted = false

        disabledSelector.ifDisabled { actionExecuted = true }

        assertTrue(actionExecuted)
    }

    @Test
    fun `DisabledFeatureFlagSelector ifEnabledOrElse returns the disabled branch`() {
        assertEquals(
            "off",
            disabledSelector.ifEnabledOrElse {
                ifEnabled { "on" }
                ifDisabled { "off" }
            },
        )
    }
}
