package org.fireescape.launcher

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** M1.1 L3: an app row with banners, and with an app that has no banner. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class AppsRowScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun banner(color: Int) =
        Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
            .asImageBitmap()

    @Test
    fun appsRow() {
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf(
                        "Apps",
                        listOf(
                            HomeTile("Banner App", image = banner(0xFF3D6DB5.toInt())),
                            HomeTile("Second App", image = banner(0xFF4C8A4C.toInt())),
                            HomeTile("No Banner App"),
                        ),
                    ),
                ),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/AppsRow.png")
    }
}
