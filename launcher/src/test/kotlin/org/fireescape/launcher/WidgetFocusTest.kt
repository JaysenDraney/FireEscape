package org.fireescape.launcher

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** M2.7 L2: header widgets are display-only; the D-pad can never land on them. */
@RunWith(RobolectricTestRunner::class)
class WidgetFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun widgetsNeverTakeFocus() {
        composeRule.setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf("Apps", listOf(HomeTile("one"), HomeTile("two"))),
                ),
                widgets = listOf(WidgetChip("Clock", "12:00")),
            )
        }
        composeRule.onNodeWithTag("widget_0").assertExists()
        composeRule.onNodeWithTag("tile_0_0").requestFocus()

        for (key in listOf(Key.DirectionUp, Key.DirectionRight, Key.DirectionLeft, Key.DirectionDown)) {
            composeRule.onNodeWithTag("tile_0_0").performKeyInput { pressKey(key) }
            // Widgets carry no focus state at all: the D-pad cannot land on them.
            val widget = composeRule.onNodeWithTag("widget_0").fetchSemanticsNode()
            org.junit.Assert.assertFalse(
                widget.config.getOrElse(SemanticsProperties.Focused) { false },
            )
        }
        // Focus stayed on the rows the whole time.
        composeRule.onNodeWithTag("tile_0_0").assertIsFocused()
    }
}
