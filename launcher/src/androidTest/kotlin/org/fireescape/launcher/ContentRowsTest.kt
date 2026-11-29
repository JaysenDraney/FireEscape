package org.fireescape.launcher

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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2.3 L4: the reference content-rows plugin is bound to a row, its required credit
 * text is displayed, and a card opens something only when the user selects it.
 */
@RunWith(AndroidJUnit4::class)
class ContentRowsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val refPkg = "org.fireescape.reference.contentrows"

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun cardsShowCreditAndOpenOnlyOnSelect() {
        val tag = "cr_${refPkg}_device"
        rule.waitUntil(15_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

        // The required credit text travels with the card and is displayed.
        assertTrue(
            "credit text not displayed",
            rule.onAllNodesWithText("Sample feed — credit: FireEscape project")
                .fetchSemanticsNodes().isNotEmpty(),
        )

        // Listing the cards must not open anything.
        assertTrue(
            "a card opened without selection; focus=${currentFocus()}",
            currentFocus().contains("org.fireescape.launcher/"),
        )

        rule.onNodeWithTag(tag).requestFocus()
        rule.onNodeWithTag(tag).performKeyInput { pressKey(Key.Enter) }
        assertTrue("selected card did not open settings", waitForForeground("com.android.tv.settings"))

        // Deep-linked settings pages pop within their own task first: Back until home.
        var home = false
        repeat(5) {
            shell("input keyevent 4")
            if (waitForForeground("org.fireescape.launcher", 3_000)) {
                home = true
                return@repeat
            }
        }
        assertTrue("Back did not return to the launcher", home)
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
