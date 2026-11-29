package org.fireescape.launcher.search

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.fireescape.plugin.catalog.CatalogTitle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** M2.4 L3: merged search results over the on-screen keyboard. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SearchResultsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchResults() {
        composeRule.setContent {
            SearchScreen(
                query = "moon",
                results = listOf(
                    CatalogTitle("moon-trip", "A Trip to the Moon", 1902, "movie", "Data: public-domain sample catalog"),
                    CatalogTitle("moon-landing", "Moon Landing Hoax?", 1969, "show", "Data: public-domain sample catalog"),
                ),
                onKey = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/SearchResults.png")
    }
}
