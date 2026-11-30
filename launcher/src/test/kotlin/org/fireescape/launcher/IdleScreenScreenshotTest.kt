package org.fireescape.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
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

/** M2.8 L3: the full-screen idle overlay above the home screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class IdleScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun idleScreen() {
        val still = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
            .also { Canvas(it).drawColor(0xFF0E2A2B.toInt()) }
            .asImageBitmap()
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(Shelf("Apps", 3)),
                idle = IdleContent(image = still),
                onIdleExit = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/IdleScreen.png")
    }
}
