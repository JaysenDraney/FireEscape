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

/** M2.7 L3: header widgets above the rows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class HeaderWidgetsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun headerWidgets() {
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(Shelf("Apps", 3)),
                widgets = listOf(
                    WidgetChip("Clock", "21:42"),
                    WidgetChip("Weather", "18 C, clear (sample)"),
                ),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/HeaderWidgets.png")
    }
}
