package org.fireescape.launcher.rows

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId
import java.time.ZonedDateTime

/** M2.2 L2: every row-editor setting is reachable and changeable with D-pad keys only. */
@RunWith(RobolectricTestRunner::class)
class RowEditorTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val slots = listOf("apps", "launchsource")
    private val time = ZonedDateTime.of(2026, 11, 25, 7, 0, 0, 0, ZoneId.of("UTC"))

    private fun show(
        pinned: String? = null,
        priority: Int? = 1,
        floor: Double? = null,
        hidden: Boolean = false,
        preview: List<String> = listOf("apps", "launchsource"),
        onPin: (String) -> Unit = {},
        onPriority: (Int?) -> Unit = {},
        onFloor: (Double?) -> Unit = {},
        onHide: () -> Unit = {},
        onMove: (Int) -> Unit = {},
        onScrub: (Int) -> Unit = {},
        onClose: () -> Unit = {},
    ) {
        composeRule.setContent {
            RowEditor(
                rowLabel = "apps",
                slots = slots,
                pinnedId = pinned,
                priority = priority,
                floor = floor,
                hidden = hidden,
                scrubTime = time,
                previewLabels = preview,
                onPin = onPin,
                onPriorityChange = onPriority,
                onFloorChange = onFloor,
                onToggleHidden = onHide,
                onMove = onMove,
                onScrubMinutes = onScrub,
                onClose = onClose,
            )
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun select(tag: String) {
        composeRule.onNodeWithTag(tag).requestFocus()
        composeRule.onNodeWithTag(tag).performKeyInput { pressKey(Key.Enter) }
    }

    @Test
    fun editorShowsEveryControl() {
        show()
        listOf(
            "row_editor", "pin_apps", "pin_launchsource",
            "prio_minus", "prio_value", "prio_plus",
            "floor_minus", "floor_value", "floor_plus",
            "move_up", "move_down", "hide_toggle",
            "scrub_minus", "scrub_time", "scrub_plus", "scrub_preview",
            "editor_done",
        ).forEach { tag -> composeRule.onNodeWithTag(tag).assertExists() }
    }

    @Test
    fun everyControlTakesFocus() {
        show()
        listOf(
            "pin_apps", "pin_launchsource", "prio_minus", "prio_plus",
            "floor_minus", "floor_plus", "move_up", "move_down", "hide_toggle",
            "scrub_minus", "scrub_plus", "editor_done",
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).requestFocus()
            composeRule.onNodeWithTag(tag).assertIsFocused()
        }
    }

    @Test
    fun pinSelectsTheSource() {
        var pinned: String? = null
        show(onPin = { pinned = it })
        select("pin_launchsource")
        assertEquals("launchsource", pinned)
    }

    @Test
    fun pinnedSourceShowsUnpinAndOverrideIndicator() {
        show(pinned = "launchsource")
        composeRule.onNodeWithText("Unpin").assertIsDisplayed()
        composeRule.onNodeWithTag("override_active").assertIsDisplayed()
    }

    @Test
    fun priorityStepperStepsUp() {
        var value: Int? = -12345
        show(priority = 2, onPriority = { value = it })
        select("prio_plus")
        assertEquals(3, value)
    }

    @Test
    fun priorityStepperStepsDownToOff() {
        var value: Int? = -12345
        show(priority = 1, onPriority = { value = it })
        select("prio_minus")
        assertNull(value)
    }

    @Test
    fun floorStepperStepsThroughAndNone() {
        var value = -1.0
        show(floor = null, onFloor = { value = it!! })
        select("floor_plus")
        assertEquals(0.1, value, 0.001)
    }

    @Test
    fun moveAndHideCallbacks() {
        var moved = 0
        var hid = false
        show(onMove = { moved = it }, onHide = { hid = true })
        select("move_up")
        assertEquals(-1, moved)
        select("move_down")
        assertEquals(1, moved)
        select("hide_toggle")
        assertEquals(true, hid)
    }

    @Test
    fun scrubberStepsThirtyMinutesAndShowsThePreview() {
        var scrubbed = 0
        show(preview = listOf("kids", "family"), onScrub = { scrubbed = it })
        composeRule.onNodeWithText("kids  /  family").assertExists()
        select("scrub_plus")
        assertEquals(30, scrubbed)
        select("scrub_minus")
        assertEquals(-30, scrubbed)
    }

    @Test
    fun doneClosesTheEditor() {
        var closed = false
        show(onClose = { closed = true })
        select("editor_done")
        assertEquals(true, closed)
    }

    @Test
    fun stepHelpersCyclePriorityAndFloor() {
        assertEquals(1, stepUp(null))
        assertEquals(null, stepUp(9))
        assertEquals(null, stepDown(1))
        assertEquals(9, stepDown(null))
        assertEquals(0.1, stepFloorUp(null)!!, 0.001)
        assertEquals(null, stepFloorUp(1.0))
        assertEquals(null, stepFloorDown(0.1))
        assertEquals(1.0, stepFloorDown(null)!!, 0.001)
    }
}
