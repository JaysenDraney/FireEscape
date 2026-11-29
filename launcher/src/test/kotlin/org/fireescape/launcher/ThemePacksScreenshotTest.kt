package org.fireescape.launcher

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.fireescape.model.ThemePackFormat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** M1.3 L3: the home screen in every bundled pack. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ThemePacksScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeInEveryBundledPack() {
        val packsDir = File("src/main/assets/packs")
        val files = packsDir.listFiles { f -> f.name.endsWith(".json") } ?: emptyArray()
        check(files.isNotEmpty()) { "no bundled packs" }
        val theme = androidx.compose.runtime.mutableStateOf(HomeTheme.Default)
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(Shelf("Apps", 4), Shelf("Settings Shortcuts", 3)),
                theme = theme.value,
            )
        }
        for (file in files.sortedBy { it.name }) {
            val pack = ThemePackFormat.parse(file.readText())
            val image = pack.backgroundImage?.let {
                val bytes = File(packsDir, it).readBytes()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
            theme.value = HomeTheme.from(pack, image)
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("src/screenshots/ThemePack-${pack.id}.png")
        }
    }
}
