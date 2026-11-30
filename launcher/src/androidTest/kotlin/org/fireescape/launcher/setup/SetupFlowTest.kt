package org.fireescape.launcher.setup

import android.os.ParcelFileDescriptor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fireescape.launcher.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * M2.9 L4: export writes the setup file, wiping settings removes the setup, and
 * importing the file through the setup screen gives back the same setup.
 */
@RunWith(AndroidJUnit4::class)
class SetupFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    companion object {
        /** Start from a clean slate: drop settings persisted by earlier runs. */
        @JvmStatic
        @org.junit.BeforeClass
        fun clearPersistedState() {
            val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("run-as org.fireescape.launcher rm -f files/settings.properties")
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun exportThenWipeThenImportRestoresTheSetup() {
        val settingsFile = File(rule.activity.filesDir, "settings.properties")
        val exportPath = File(
            rule.activity.getExternalFilesDir(null) ?: rule.activity.filesDir,
            "fireescape-setup.json",
        ).absolutePath

        // A distinctive setup: the launch-source row at priority 7.
        settingsFile.writeText(
            "row.setups=[{\"slot\":\"launchsource\",\"priority\":7,\"floor\":null,\"hidden\":false}]\n",
        )
        rule.activityRule.scenario.recreate()

        rule.waitUntil(15_000) {
            rule.onAllNodesWithTag("setup_entry").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("setup_entry").requestFocus()
        rule.onNodeWithTag("setup_entry").performKeyInput { pressKey(Key.Enter) }
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("setup_export").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithTag("setup_export").requestFocus()
        rule.onNodeWithTag("setup_export").performKeyInput { pressKey(Key.Enter) }
        rule.onNodeWithTag("setup_status").assertTextEquals("Exported to $exportPath")

        // Wipe the settings; the setup is gone from the store.
        settingsFile.writeText("")

        // Importing the file gives the same setup back.
        rule.onNodeWithTag("setup_import").requestFocus()
        rule.onNodeWithTag("setup_import").performKeyInput { pressKey(Key.Enter) }
        rule.onNodeWithTag("setup_status").assertTextEquals("Imported setup")

        val restored = java.util.Properties().also { props ->
            settingsFile.inputStream().use { props.load(it) }
        }.getProperty("row.setups") ?: ""
        assertTrue("restored settings lost the row setup: $restored", restored.contains("launchsource"))
        assertTrue("restored settings lost the priority: $restored", restored.contains("\"priority\":7"))

        // Back home, and the home screen still works.
        shell("input keyevent 4")
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("setup_entry").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
