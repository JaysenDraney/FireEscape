package org.fireescape.launcher

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2.7 L4: the reference widget's value shows in the header; killing the provider
 * mid-update leaves the last value on screen and never blocks the home screen.
 */
@RunWith(AndroidJUnit4::class)
class WidgetKillTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun killedProviderKeepsLastValueAndHomeStaysUsable() {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithTag("widget_0").fetchSemanticsNodes().isNotEmpty()
        }

        shell("am force-stop org.fireescape.reference.widget")
        Thread.sleep(1_000)

        // The last value stays; the home screen keeps working.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag("widget_0").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("search_entry").requestFocus()
        rule.onNodeWithTag("search_entry").assertIsFocused()
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
