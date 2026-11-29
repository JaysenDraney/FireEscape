package org.fireescape.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** M2.2 L1: manual overrides expire at the next schedule change. */
class OverridePolicyTest {

    private val priorities = listOf("apps" to 1, "launchsource" to 2)

    @Test
    fun signatureIsStableAndOrderSensitive() {
        assertEquals(
            OverridePolicy.signature(priorities),
            OverridePolicy.signature(listOf("apps" to 1, "launchsource" to 2)),
        )
        assertFalse(
            OverridePolicy.signature(priorities) ==
                OverridePolicy.signature(listOf("launchsource" to 2, "apps" to 1)),
        )
    }

    @Test
    fun overrideStaysValidWhileTheScheduleIsUnchanged() {
        val signature = OverridePolicy.signature(priorities)
        val override = RowOverride(0, "launchsource", signature)
        assertTrue(OverridePolicy.isStillValid(override, OverridePolicy.signature(priorities)))
    }

    @Test
    fun overrideExpiresOnTheNextScheduleChange() {
        val override = RowOverride(0, "launchsource", OverridePolicy.signature(priorities))
        val changed = listOf("apps" to 2, "launchsource" to 1)
        assertFalse(OverridePolicy.isStillValid(override, OverridePolicy.signature(changed)))
    }

    @Test
    fun offIsDistinctFromAnyPriority() {
        val off = listOf("apps" to null)
        val one = listOf("apps" to 1)
        assertFalse(
            OverridePolicy.signature(off) == OverridePolicy.signature(one),
        )
    }
}
