package org.fireescape.launcher.rows

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.fireescape.model.Layout
import org.fireescape.model.PrioritySchedule
import org.fireescape.model.RowBinding
import org.fireescape.model.RowFiller
import org.fireescape.model.ScheduleRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** M2.2 L3: the editing screen states and the scrubber at two times of day. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class RowEditorScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val slots = listOf("apps", "launchsource")
    private val zone = ZoneId.of("UTC")

    private fun editor(
        file: String,
        pinned: String? = null,
        priority: Int? = 1,
        scrubHour: Int = 7,
        preview: List<String> = slots,
    ) {
        composeRule.setContent {
            RowEditor(
                rowLabel = "apps",
                slots = slots,
                pinnedId = pinned,
                priority = priority,
                floor = 0.3,
                hidden = false,
                scrubTime = ZonedDateTime.of(2026, 11, 25, scrubHour, 0, 0, 0, zone),
                previewLabels = preview,
                onPin = {}, onPriorityChange = {}, onFloorChange = {},
                onToggleHidden = {}, onMove = {}, onScrubMinutes = {}, onClose = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/$file")
    }

    @Test
    fun editorDefault() = editor("RowEdit-default.png")

    @Test
    fun editorWithOverride() = editor("RowEdit-override.png", pinned = "launchsource")

    /** The scrubber preview uses the same M2.1 engine the launcher uses. */
    private fun enginePreview(hour: Int): List<String> {
        val bindings = listOf(
            RowBinding("apps", "Apps", "apps", PrioritySchedule(1)),
            RowBinding(
                "launchsource", "Settings Shortcuts", "launchsource",
                PrioritySchedule(2, listOf(ScheduleRule(DayOfWeek.entries.toSet(), LocalTime.of(18, 0), LocalTime.of(23, 0), 1))),
            ),
        )
        return RowFiller.fill(Layout(-1), bindings, emptyMap(), ZonedDateTime.of(2026, 11, 25, hour, 0, 0, 0, zone))
            .rows.map { it.binding.label }
    }

    @Test
    fun scrubberMorning() = editor("Scrubber-morning.png", scrubHour = 7, preview = enginePreview(7))

    @Test
    fun scrubberEvening() = editor("Scrubber-evening.png", scrubHour = 19, preview = enginePreview(19))
}
