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

/** M2.6 L3: the hero slot and recommendation row, with and without a backdrop. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class RecommendationHeroScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val row = listOf(
        Shelf(
            "For you",
            listOf(
                HomeTile("A Trip to the Moon", credit = "Local pick at CANDIDATE_POOL"),
                HomeTile("The Cabinet of Dr. Caligari", credit = "Local pick at CANDIDATE_POOL"),
            ),
        ),
    )

    private fun backdrop() = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
        .also { Canvas(it).drawColor(0xFF17444A.toInt()) }
        .asImageBitmap()

    @Test
    fun heroWithBackdrop() {
        composeRule.setContent {
            HomeScreen(
                shelves = row,
                hero = HeroSlot("A Trip to the Moon", "The first science-fiction film", backdrop()),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/RecommendationHero.png")
    }

    @Test
    fun heroFallsBackWithoutBackdrop() {
        composeRule.setContent {
            HomeScreen(
                shelves = row,
                hero = HeroSlot("The Cabinet of Dr. Caligari", "A tale of madness and control", null),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/RecommendationHeroFallback.png")
    }
}
