package org.fireescape.launcher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

/** M1.1 L1: app list sorting and filtering. */
class AppListTest {

    @Test
    fun sortsByLabelIgnoringCase() {
        val entries = listOf(
            AppInfo("c", "zeta"),
            AppInfo("a", "Alpha"),
            AppInfo("b", "beta"),
        )
        assertEquals(listOf("a", "b", "c"), AppList.normalize(entries, "self").map { it.packageName })
    }

    @Test
    fun dropsTheLauncherItself() {
        val entries = listOf(AppInfo("self", "FireEscape"), AppInfo("a", "Alpha"))
        assertEquals(listOf("a"), AppList.normalize(entries, "self").map { it.packageName })
    }

    @Test
    fun dedupesByPackageKeepingTheFirst() {
        val entries = listOf(AppInfo("a", "First"), AppInfo("a", "Second"), AppInfo("b", "Beta"))
        val normalized = AppList.normalize(entries, "self")
        assertEquals(listOf("b", "a"), normalized.map { it.packageName })
        assertEquals("First", normalized.first { it.packageName == "a" }.label)
    }

    @Test
    fun emptyListStaysEmpty() {
        assertEquals(emptyList<AppInfo>(), AppList.normalize(emptyList(), "self"))
    }
}
