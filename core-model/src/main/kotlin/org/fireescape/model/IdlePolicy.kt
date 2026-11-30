package org.fireescape.model

/**
 * When the home screen goes idle (M2.8). Pure time math so the rule is testable
 * without a clock: the launcher feeds input timestamps and asks whether the timeout
 * has passed. A clock that moves backwards never triggers idle.
 */
object IdlePolicy {
    fun shouldGoIdle(lastInputMs: Long, nowMs: Long, timeoutMs: Long): Boolean =
        nowMs >= lastInputMs && nowMs - lastInputMs >= timeoutMs
}
