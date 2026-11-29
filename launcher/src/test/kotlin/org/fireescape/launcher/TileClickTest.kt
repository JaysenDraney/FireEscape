package org.fireescape.launcher

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** M1.1 L2: D-pad Select on a tile invokes its action, with a banner or without. */
@RunWith(RobolectricTestRunner::class)
class TileClickTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    private fun select(tag: String) {
        composeRule.onNodeWithTag(tag).requestFocus()
        composeRule.onNodeWithTag(tag).performKeyInput { pressKey(Key.Enter) }
    }

    @Test
    fun selectOnTheTileInvokesItsAction() {
        var clicked = false
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf("Apps", listOf(HomeTile("Some App", onClick = { clicked = true }))),
                ),
            )
        }
        select("tile_0_0")
        assertTrue("tile action did not run", clicked)
    }

    @Test
    fun selectOnTheBannerImageInvokesItsAction() {
        var clicked = false
        val banner = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).asImageBitmap()
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf("Apps", listOf(HomeTile("Some App", image = banner, onClick = { clicked = true }))),
                ),
            )
        }
        select("tile_0_0")
        assertTrue("banner tile action did not run", clicked)
    }
}
