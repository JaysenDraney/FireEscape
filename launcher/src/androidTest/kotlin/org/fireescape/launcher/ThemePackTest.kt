package org.fireescape.launcher

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * M1.3 L4: install a pack from a file and switch to it without a restart; a pack with
 * executable content is rejected and the current theme stays.
 */
@RunWith(AndroidJUnit4::class)
class ThemePackTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun installPackFromFileAndSwitchLive() {
        val activity = rule.activity
        val packsDir = File(activity.filesDir, "packs")

        val good = File(packsDir, "file-pack")
        good.mkdirs()
        File(good, "pack.json").writeText(
            """
            {
              "schemaVersion": 1,
              "id": "file-pack",
              "name": "File Pack",
              "colors": {
                "background": "#201018",
                "surface": "#3A2430",
                "text": "#FFFFFF",
                "accent": "#F2B36D"
              },
              "rows": [ { "slot": "apps" } ]
            }
            """.trimIndent(),
        )
        shell("am broadcast -a ${MainActivity.ACTION_SELECT_THEME} --es pack file-pack -p org.fireescape.launcher")
        rule.waitUntil(10_000) { MainActivity.currentPackId == "file-pack" }
        // Same activity instance: the switch recomposed, it did not restart.
        assertSame(activity, rule.activity)
        rule.onNodeWithText("FireEscape").assertIsDisplayed()

        val evil = File(packsDir, "evil-pack")
        evil.mkdirs()
        File(evil, "pack.json").writeText(
            """
            {
              "schemaVersion": 1,
              "id": "evil-pack",
              "name": "Evil Pack",
              "colors": {
                "background": "#000000",
                "surface": "#111111",
                "text": "#FFFFFF",
                "accent": "#FFFFFF"
              },
              "script": "doEvil()"
            }
            """.trimIndent(),
        )
        shell("am broadcast -a ${MainActivity.ACTION_SELECT_THEME} --es pack evil-pack -p org.fireescape.launcher")
        Thread.sleep(1_500)
        assertEquals("rejected pack must not replace the current theme", "file-pack", MainActivity.currentPackId)
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
