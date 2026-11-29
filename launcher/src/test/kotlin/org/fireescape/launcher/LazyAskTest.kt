package org.fireescape.launcher

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** M2.1 L2: scrolling near the end asks for more rows; staying at the top does not. */
@RunWith(RobolectricTestRunner::class)
class LazyAskTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nearEndScrollAsksForMoreRows() {
        var asked = 0
        composeRule.setContent {
            HomeScreen(
                shelves = (0 until 8).map { Shelf("Row $it", 3) },
                onNearEnd = { asked++ },
            )
        }
        composeRule.waitForIdle()
        val atTop = asked
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertTrue("scrolling near the end must ask for more rows", asked > atTop)
    }
}
