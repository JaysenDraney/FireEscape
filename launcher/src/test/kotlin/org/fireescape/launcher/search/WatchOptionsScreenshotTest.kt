package org.fireescape.launcher.search

import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.fireescape.plugin.availability.WatchOption
import org.fireescape.plugin.catalog.CatalogTitle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** M2.5 L3: watch options for a selected title, over the search screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class WatchOptionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun watchOptions() {
        composeRule.setContent {
            SearchScreen(
                query = "moon",
                results = listOf(
                    CatalogTitle("moon-trip", "A Trip to the Moon", 1902, "movie", "Data: public-domain sample catalog"),
                ),
                onKey = {},
                selected = CatalogTitle("moon-trip", "A Trip to the Moon", 1902, "movie", "Data: public-domain sample catalog"),
                options = listOf(
                    WatchOption("deeplink", "Spike Sample", "free", Intent(Intent.ACTION_VIEW)),
                    WatchOption("home", "Spike Sample", "included", Intent(Intent.ACTION_VIEW)),
                ),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/WatchOptions.png")
    }
}
