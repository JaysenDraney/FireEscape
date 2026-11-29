package org.fireescape.launcher

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** M1.2 L3: a row of plugin items, as the reference launch source offers them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class PluginItemsRowScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pluginItemsRow() {
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf(
                        "Settings Shortcuts",
                        listOf(
                            HomeTile("Display settings"),
                            HomeTile("Sound settings"),
                            HomeTile("About this TV"),
                        ),
                    ),
                ),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/PluginItemsRow.png")
    }
}
