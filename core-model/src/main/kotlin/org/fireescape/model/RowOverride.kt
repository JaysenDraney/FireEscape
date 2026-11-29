package org.fireescape.model

/**
 * A manual override pins a binding into a row. Decision D37: it lasts until the next
 * schedule change — detected by comparing the priority signature taken when the
 * override was set with the current one.
 */
data class RowOverride(val rowIndex: Int, val bindingId: String, val signature: String)

object OverridePolicy {

    /** A stable, order-sensitive signature of every binding's current priority. */
    fun signature(priorities: List<Pair<String, Int?>>): String =
        priorities.joinToString(",") { (id, priority) -> "$id=${priority ?: "off"}" }

    fun isStillValid(override: RowOverride, currentSignature: String): Boolean =
        override.signature == currentSignature
}
