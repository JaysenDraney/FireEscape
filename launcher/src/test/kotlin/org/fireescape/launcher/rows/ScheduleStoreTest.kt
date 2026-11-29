package org.fireescape.launcher.rows

import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.RowOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** M2.2 L1: row setups and overrides persist and survive a fresh store. */
class ScheduleStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun store(file: String = "settings.properties") =
        ScheduleStore(SettingsStore(folder.newFile(file)))

    @Test
    fun setupsRoundTrip() {
        val store = store()
        val setups = listOf(
            RowSetup("apps", 1, null, false),
            RowSetup("launchsource", null, 0.5, true),
        )
        store.saveSetups(setups)
        assertEquals(setups, store.setups())
    }

    @Test
    fun overridesRoundTrip() {
        val store = store()
        val overrides = listOf(RowOverride(0, "launchsource", "apps=1,launchsource=2"))
        store.saveOverrides(overrides)
        assertEquals(overrides, store.overrides())
    }

    @Test
    fun survivesAFreshStoreInstance() {
        val store = store("settings2.properties")
        store.saveSetups(listOf(RowSetup("apps", 2, 0.3, false)))
        store.saveOverrides(listOf(RowOverride(0, "apps", "sig")))
        val settings = (store as ScheduleStore)
        val file = folder.root.listFiles()!!.first { it.name == "settings2.properties" }
        val reopened = ScheduleStore(SettingsStore(file))
        assertEquals(2, reopened.setups()[0].defaultPriority)
        assertEquals("sig", reopened.overrides()[0].signature)
    }

    @Test
    fun emptyByDefault() {
        val store = store("settings3.properties")
        assertTrue(store.setups().isEmpty())
        assertTrue(store.overrides().isEmpty())
        assertNull(store.setups().firstOrNull())
    }
}
