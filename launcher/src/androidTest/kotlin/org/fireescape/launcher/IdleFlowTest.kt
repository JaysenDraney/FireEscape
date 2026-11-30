package org.fireescape.launcher

import android.os.ParcelFileDescriptor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2.8 L4: the reference idle provider's ambient still covers the home screen when
 * idle is forced; one remote button leaves it and focus is back on the focused tile.
 */
@RunWith(AndroidJUnit4::class)
class IdleFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val spikeTile = "app_org.fireescape.spike.plugin"

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun forcedIdleShowsAmbientAndAnyButtonReturnsFocus() {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithTag(spikeTile).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag(spikeTile).requestFocus()

        shell("am broadcast -a org.fireescape.launcher.FORCE_IDLE")
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("idle_overlay").fetchSemanticsNodes().isNotEmpty()
        }

        // One button leaves idle; the shelves kept focus underneath.
        shell("input keyevent 23")
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("idle_overlay").fetchSemanticsNodes().isEmpty()
        }
        rule.onNodeWithTag(spikeTile).assertIsFocused()

        // And the next Select still activates the tile as usual.
        rule.onNodeWithTag(spikeTile).performKeyInput { pressKey(Key.Enter) }
        assertTrue(
            "tile did not open after leaving idle; focus=${currentFocus()}",
            waitForForeground("org.fireescape.spike.plugin"),
        )
        shell("input keyevent 4")
    }

    private fun currentFocus(): String =
        shell("dumpsys window").lines().firstOrNull { it.contains("mCurrentFocus") } ?: "none"

    private fun waitForForeground(pkg: String, timeoutMs: Long = 15_000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (currentFocus().contains("$pkg/")) return true
            Thread.sleep(200)
        }
        return false
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
