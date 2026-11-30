package org.fireescape.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** M2.8 L2: any button leaves idle, and focus returns to where it was. */
@RunWith(RobolectricTestRunner::class)
class IdleFocusRestoreTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun still() = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
        .also { Canvas(it).drawColor(0xFF0E2A2B.toInt()) }
        .asImageBitmap()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun anyButtonLeavesIdleAndFocusReturns() {
        var idle by mutableStateOf<IdleContent?>(IdleContent(image = still()))
        val exits = mutableListOf<Unit>()
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(Shelf("Apps", listOf(HomeTile("one"), HomeTile("two")))),
                idle = idle,
                onIdleExit = {
                    exits.add(Unit)
                    idle = null
                },
            )
        }

        // The overlay covers the rows; the rows keep their focus underneath.
        composeRule.onNodeWithTag("idle_overlay").assertExists()
        composeRule.onNodeWithTag("tile_0_0").requestFocus()

        // One button press leaves idle and is consumed: no tile activation, one exit.
        composeRule.onNodeWithTag("tile_0_0").performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, exits.size)
        composeRule.onAllNodesWithTag("idle_overlay").fetchSemanticsNodes().let {
            assertTrue("idle overlay still shown", it.isEmpty())
        }
        composeRule.onNodeWithTag("tile_0_0").assertIsFocused()
    }
}
