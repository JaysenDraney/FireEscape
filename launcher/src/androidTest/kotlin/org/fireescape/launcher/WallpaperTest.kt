package org.fireescape.launcher

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M1.4 L4: with no provider the theme background shows; installed, the still works;
 * selected, the video plays; killed, the launcher falls back to the theme background.
 */
@RunWith(AndroidJUnit4::class)
class WallpaperTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val refPkg = "org.fireescape.reference.wallpaper"
    private val apkPath = "/data/local/tmp/refwall.apk"

    @Test
    fun stillVideoAndFallbackAfterKill() {
        val source = rule.activity.packageManager.getApplicationInfo(refPkg, 0).sourceDir
        shell("cp $source $apkPath")
        try {
            shell("pm uninstall $refPkg")
            rule.waitUntil(10_000) { MainActivity.wallpaperKind in setOf("none", "fallback") }

            shell("pm install -r $apkPath")
            rule.waitUntil(20_000) { MainActivity.wallpaperKind == "still" }

            shell(
                "am broadcast -a ${MainActivity.ACTION_SELECT_WALLPAPER} --es media video " +
                    "-p org.fireescape.launcher",
            )
            rule.waitUntil(20_000) { MainActivity.wallpaperKind == "video" }

            shell("am force-stop $refPkg")
            rule.waitUntil(20_000) { MainActivity.wallpaperKind == "fallback" }
            rule.onNodeWithText("FireEscape").assertIsDisplayed()
        } finally {
            shell("pm install -r $apkPath")
        }
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
