package org.fireescape.plugin.launchsource

/** The published launch sources contract, launchsource/1 (M1.2). */
object LaunchSourceContract {
    const val API = "launchsource/1"
    const val ACTION = "org.fireescape.plugin.LAUNCH_SOURCE"
    const val TIMEOUT_MS = 2_000L

    /**
     * Item list rules: non-blank ids and labels, unique ids. Throws
     * IllegalArgumentException naming the broken rule; the launcher then skips the row.
     */
    fun validateItems(items: List<LaunchItem>): List<LaunchItem> {
        val seen = mutableSetOf<String>()
        for (item in items) {
            require(item.id.isNotBlank()) { "item id is blank" }
            require(item.label.isNotBlank()) { "item label is blank for ${item.id}" }
            require(seen.add(item.id)) { "duplicate item id ${item.id}" }
        }
        return items
    }
}
