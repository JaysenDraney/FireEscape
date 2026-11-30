package org.fireescape.launcher.setup

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** M2.9 L3: the setup screen with its export and import tiles. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SetupScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setupScreen() {
        composeRule.setContent {
            SetupScreen(
                status = "Exported to /storage/emulated/0/Android/data/org.fireescape.launcher/files/fireescape-setup.json",
                onExport = {},
                onImport = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/SetupScreen.png")
    }
}
