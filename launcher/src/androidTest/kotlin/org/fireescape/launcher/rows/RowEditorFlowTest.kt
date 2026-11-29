package org.fireescape.launcher.rows

import android.os.ParcelFileDescriptor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fireescape.launcher.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2.2 L4: long-press Select on a row opens the editor; pinning a source there takes
 * effect without a restart and survives an activity recreation.
 */
@RunWith(AndroidJUnit4::class)
class RowEditorFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    companion object {
        /** Start from default row order: drop any overrides/setup persisted by earlier runs. */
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
    fun longPressOpensEditorAndPinTakesEffectAndSurvivesRestart() {
        val spikeTile = "app_org.fireescape.spike.plugin"
        rule.waitUntil(15_000) {
            rule.onAllNodesWithTag(spikeTile).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag(spikeTile).requestFocus()
        shell("input keyevent --longpress 23")
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag("row_editor").fetchSemanticsNodes().isNotEmpty()
        }

        // Start from a known state: a previous run may have left the row pinned,
        // and pinning an already-pinned row unpins it.
        rule.onNodeWithTag("pin_launchsource").requestFocus()
        if (rule.onAllNodesWithTag("override_active").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithTag("pin_launchsource").performKeyInput { pressKey(Key.Enter) }
            rule.waitUntil(10_000) { !launchSourceIsRowZero() }
        }

        // Pin the launch-source row into row 0.
        rule.onNodeWithTag("pin_launchsource").performKeyInput { pressKey(Key.Enter) }
        rule.waitForIdle()

        // The pin took effect without a restart: launch source now precedes apps.
        rule.waitUntil(15_000) { launchSourceIsRowZero() }

        rule.activityRule.scenario.recreate()
        rule.waitUntil(15_000) { launchSourceIsRowZero() }
    }

    /**
     * The launch-source shelf is row 0 when its title node precedes the Apps title node
     * in the semantics tree (tree order follows layout order within the shelves column).
     */
    private fun launchSourceIsRowZero(): Boolean {
        val ls = rule.onAllNodesWithText("Settings Shortcuts").fetchSemanticsNodes().firstOrNull()
            ?: return false
        val apps = rule.onAllNodesWithText("Apps").fetchSemanticsNodes().firstOrNull()
            ?: return false
        return ls.id < apps.id
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
