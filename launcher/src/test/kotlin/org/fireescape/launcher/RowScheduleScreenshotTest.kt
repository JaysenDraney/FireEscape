package org.fireescape.launcher

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.fireescape.model.RowBinding
import org.fireescape.model.Confidence
import org.fireescape.model.Layout
import org.fireescape.model.PrioritySchedule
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

/** M2.1 L3: the home screen at the three times of day from the concepts example. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class RowScheduleScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val weekdays = DayOfWeek.entries.filter { it != DayOfWeek.SATURDAY && it != DayOfWeek.SUNDAY }.toSet()
    private val morning = LocalTime.of(6, 0) to LocalTime.of(8, 30)
    private val evening = LocalTime.of(18, 0) to LocalTime.of(23, 0)

    private fun rule(days: Set<DayOfWeek>, window: Pair<LocalTime, LocalTime>, priority: Int?) =
        ScheduleRule(days, window.first, window.second, priority)

    private fun bindings() = listOf(
        RowBinding("kids", "For the kids", "cards", PrioritySchedule(2, listOf(rule(weekdays, morning, 1), rule(DayOfWeek.entries.toSet(), evening, 3)))),
        RowBinding("family", "For the family", "cards", PrioritySchedule(1, listOf(rule(weekdays, morning, 2), rule(DayOfWeek.entries.toSet(), evening, 2)))),
        RowBinding("parents", "For parents", "cards", PrioritySchedule(3, listOf(rule(DayOfWeek.entries.toSet(), evening, 1)))),
    )

    private fun capture(hour: Int, file: String) {
        val at = ZonedDateTime.of(2026, 11, 25, hour, 0, 0, 0, ZoneId.of("UTC"))
        val result = RowFiller.fill(Layout(2), bindings(), emptyMap<String, Confidence>(), at)
        composeRule.setContent {
            HomeScreen(
                shelves = result.rows.map { row ->
                    Shelf(row.binding.label, listOf(HomeTile("${row.binding.id} pick 1"), HomeTile("${row.binding.id} pick 2")))
                },
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/$file")
    }

    @Test
    fun weekdayMorning() = capture(7, "RowSchedule-morning.png")

    @Test
    fun evening() = capture(19, "RowSchedule-evening.png")

    @Test
    fun otherTimes() = capture(12, "RowSchedule-other.png")
}
