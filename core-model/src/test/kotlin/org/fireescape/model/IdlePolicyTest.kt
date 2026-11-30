package org.fireescape.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** M2.8 L1: the idle timer rule. */
class IdlePolicyTest {

    @Test
    fun idleOnceTheTimeoutHasPassed() {
        assertTrue(IdlePolicy.shouldGoIdle(lastInputMs = 0, nowMs = 5_000, timeoutMs = 5_000))
        assertTrue(IdlePolicy.shouldGoIdle(lastInputMs = 0, nowMs = 6_000, timeoutMs = 5_000))
    }

    @Test
    fun notIdleBeforeTheTimeout() {
        assertFalse(IdlePolicy.shouldGoIdle(lastInputMs = 0, nowMs = 4_999, timeoutMs = 5_000))
    }

    @Test
    fun freshInputResetsTheTimer() {
        assertFalse(IdlePolicy.shouldGoIdle(lastInputMs = 4_000, nowMs = 6_000, timeoutMs = 5_000))
    }

    @Test
    fun aClockThatMovesBackwardsNeverTriggersIdle() {
        assertFalse(IdlePolicy.shouldGoIdle(lastInputMs = 9_000, nowMs = 1_000, timeoutMs = 5_000))
    }
}
