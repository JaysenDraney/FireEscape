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

/** M2.3 L3: a row of content cards, with the credit text their source requires. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ContentRowScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun art(color: Int) = Bitmap.createBitmap(400, 225, Bitmap.Config.ARGB_8888)
        .also { Canvas(it).drawColor(color) }
        .asImageBitmap()

    @Test
    fun contentRow() {
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf(
                        "Featured Cards",
                        listOf(
                            HomeTile(
                                label = "FireEscape docs",
                                image = art(0xFF17444A.toInt()),
                                credit = "Sample feed — credit: FireEscape project",
                            ),
                            HomeTile(
                                label = "Roadmap",
                                image = art(0xFF0E2A2B.toInt()),
                                credit = "Sample feed — credit: FireEscape project",
                            ),
                            HomeTile(
                                label = "About this TV",
                                credit = "Sample feed — credit: FireEscape project",
                            ),
                        ),
                    ),
                ),
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/ContentRow.png")
    }
}
