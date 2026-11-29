package org.fireescape.launcher

import android.os.ParcelFileDescriptor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
 * M1.1 L4: install a test app and it appears in the row without a restart; open it;
 * Back returns to the launcher; uninstall it and it disappears. The spike sample APK
 * carries the launchable TV entry; it is restored afterwards for the other L4 suites.
 */
@RunWith(AndroidJUnit4::class)
class AppsRowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val spikePkg = "org.fireescape.spike.plugin"
    private val apkPath = "/data/local/tmp/spike-m11.apk"

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun installOpenUninstallUpdatesTheRowLive() {
        val source = rule.activity.packageManager.getApplicationInfo(spikePkg, 0).sourceDir
        shell("cp $source $apkPath")
        try {
            // Removing the app updates the row without a restart.
            val removed = shell("pm uninstall $spikePkg")
            assertTrue("uninstall said: $removed", removed.contains("Success"))
            rule.waitUntil(10_000) { spikeTiles().isEmpty() }

            // Installing it makes it appear.
            val installed = shell("pm install -r $apkPath")
            assertTrue("install said: $installed", installed.contains("Success"))
            rule.waitUntil(10_000) { spikeTiles().isNotEmpty() }

            // Selecting it with the D-pad opens it.
            rule.onNodeWithTag("app_$spikePkg").requestFocus()
            rule.onNodeWithTag("app_$spikePkg").performKeyInput { pressKey(Key.Enter) }
            assertTrue(
                "spike app did not come to the front; focus=${currentFocus()}",
                waitForForeground(spikePkg),
            )

            // Back from the app returns to the launcher.
            shell("input keyevent 4")
            assertTrue("Back did not return to the launcher", waitForForeground("org.fireescape.launcher"))

            // Uninstalling again removes it from the row.
            shell("pm uninstall $spikePkg")
            rule.waitUntil(10_000) { spikeTiles().isEmpty() }
        } finally {
            shell("pm install -r $apkPath")
        }
    }

    private fun spikeTiles() =
        rule.onAllNodesWithContentDescription("Spike Sample").fetchSemanticsNodes()

    private fun currentFocus(): String =
        shell("dumpsys window").lines().firstOrNull { it.contains("mCurrentFocus") } ?: "none"

    private fun waitForForeground(pkg: String): Boolean {
        val deadline = System.currentTimeMillis() + 15_000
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
