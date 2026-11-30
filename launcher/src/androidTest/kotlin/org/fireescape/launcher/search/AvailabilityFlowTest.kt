package org.fireescape.launcher.search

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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2.5 L4: selecting a search result lists watch options from the reference
 * availability resolver; selecting the mapped option opens the target app at the
 * title through its deep link. Back returns to the launcher.
 */
@RunWith(AndroidJUnit4::class)
class AvailabilityFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val spikePkg = "org.fireescape.spike.plugin"

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun watchOptionOpensTheResolvedDeepLink() {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithTag("search_entry").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("search_entry").requestFocus()
        rule.onNodeWithTag("search_entry").performKeyInput { pressKey(Key.Enter) }
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("key_a").fetchSemanticsNodes().isNotEmpty()
        }

        for (key in listOf("m", "o", "o", "n")) {
            rule.onNodeWithTag("key_$key").requestFocus()
            rule.onNodeWithTag("key_$key").performKeyInput { pressKey(Key.Enter) }
        }
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("A Trip to the Moon").fetchSemanticsNodes().isNotEmpty()
        }

        // Selecting the result lists the resolver's watch options.
        rule.onNodeWithTag("result_0").requestFocus()
        rule.onNodeWithTag("result_0").performKeyInput { pressKey(Key.Enter) }
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("watch_0").fetchSemanticsNodes().isNotEmpty()
        }

        // Selecting the mapped option opens the target app at the title.
        rule.onNodeWithTag("watch_0").requestFocus()
        rule.onNodeWithTag("watch_0").performKeyInput { pressKey(Key.Enter) }
        assertTrue(
            "deep link did not open the target app; focus=${currentFocus()}",
            waitForForeground(spikePkg),
        )

        // Back out of the target app and the search screen. A key sent while an
        // activity is still resuming can be dropped on a slow emulator, so retry
        // until the search keyboard is gone instead of sending a fixed count.
        var backHome = false
        repeat(6) {
            shell("input keyevent 4")
            if (runCatching {
                rule.waitUntil(2_000) {
                    rule.onAllNodesWithTag("key_a").fetchSemanticsNodes().isEmpty()
                }
            }.isSuccess) {
                backHome = true
                return@repeat
            }
        }
        assertTrue(
            "Back did not return to the launcher; focus=${currentFocus()}",
            backHome && currentFocus().contains("org.fireescape.launcher/org.fireescape.launcher.MainActivity"),
        )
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
