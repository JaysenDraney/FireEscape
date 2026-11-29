package org.fireescape.launcher

import android.graphics.BitmapFactory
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
import java.io.File

/** M1.3 L3 carried into M1.4: home with a still wallpaper, and with the fallback. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class WallpaperScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeWithStillWallpaper() {
        val bytes = File("../reference-wallpaper/src/main/assets/still.png").readBytes()
        val image = BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
        composeRule.setContent {
            HomeScreen(shelves = listOf(Shelf("Apps", 4)), wallpaperImage = image)
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/WallpaperStill.png")
    }

    @Test
    fun homeWithFallbackBackground() {
        composeRule.setContent {
            HomeScreen(shelves = listOf(Shelf("Apps", 4)))
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/WallpaperFallback.png")
    }
}
