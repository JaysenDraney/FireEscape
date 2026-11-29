package org.fireescape.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** M2.1 L1: the concepts-page example as a test table, plus schedule and confidence edges. */
class RowFillerTest {

    private val weekdays = DayOfWeek.entries.filter { it != DayOfWeek.SATURDAY && it != DayOfWeek.SUNDAY }.toSet()
    private val morning = LocalTime.of(6, 0) to LocalTime.of(8, 30)
    private val evening = LocalTime.of(18, 0) to LocalTime.of(23, 0)

    private fun rule(days: Set<DayOfWeek>, window: Pair<LocalTime, LocalTime>, priority: Int?) =
        ScheduleRule(days, window.first, window.second, priority)

    /** The three-provider example from the concepts page. */
    private fun exampleBindings() = listOf(
        RowBinding(
            "kids", "For the kids", "cards",
            PrioritySchedule(2, listOf(rule(weekdays, morning, 1), rule(DayOfWeek.entries.toSet(), evening, 3))),
        ),
        RowBinding(
            "family", "For the family", "cards",
            PrioritySchedule(1, listOf(rule(weekdays, morning, 2), rule(DayOfWeek.entries.toSet(), evening, 2))),
        ),
        RowBinding(
            "parents", "For parents", "cards",
            PrioritySchedule(3, listOf(rule(DayOfWeek.entries.toSet(), evening, 1))),
        ),
    )

    private fun at(hour: Int, minute: Int = 0): ZonedDateTime =
        ZonedDateTime.of(2026, 11, 25, hour, minute, 0, 0, ZoneId.of("UTC")) // a Wednesday

    private fun rowsAt(bindings: List<RowBinding>, time: ZonedDateTime, confidence: Map<String, Confidence> = emptyMap()) =
        RowFiller.fill(Layout(2), bindings, confidence, time).rows.map { it.binding.id }

    @Test
    fun weekdayMorningRowsAreKidsThenFamily() {
        assertEquals(listOf("kids", "family"), rowsAt(exampleBindings(), at(7)))
    }

    @Test
    fun eveningRowsAreParentsThenFamily() {
        assertEquals(listOf("parents", "family"), rowsAt(exampleBindings(), at(19)))
    }

    @Test
    fun otherTimesRowsAreFamilyThenKids() {
        assertEquals(listOf("family", "kids"), rowsAt(exampleBindings(), at(12)))
    }

    @Test
    fun unusedBindingsAreNotAskedForAnything() {
        val calls = mutableMapOf<String, Int>()
        val result = RowFiller.fill(Layout(2), exampleBindings(), emptyMap(), at(7))
        // The launcher asks only the filled rows, in order.
        result.rows.forEach { calls[it.binding.id] = (calls[it.binding.id] ?: 0) + 1 }
        assertEquals(listOf("kids", "family"), result.rows.map { it.binding.id })
        assertEquals(listOf("parents"), result.unused.map { it.id })
        assertEquals(0, calls["parents"] ?: 0)
    }

    @Test
    fun unlimitedLayoutUsesEveryBinding() {
        val result = RowFiller.fill(Layout(-1), exampleBindings(), emptyMap(), at(7))
        assertEquals(3, result.rows.size)
        assertTrue(result.unused.isEmpty())
    }

    @Test
    fun confidenceNeverOutranksPriority() {
        val confidence = mapOf("parents" to Confidence(1.0), "kids" to Confidence(0.1))
        assertEquals(listOf("kids", "family"), rowsAt(exampleBindings(), at(7), confidence))
    }

    @Test
    fun confidenceBreaksPriorityTies() {
        val bindings = listOf(
            RowBinding("a", "A", "cards", PrioritySchedule(1)),
            RowBinding("b", "B", "cards", PrioritySchedule(1)),
        )
        val confidence = mapOf("a" to Confidence(0.2), "b" to Confidence(0.9))
        assertEquals(listOf("b", "a"), rowsAt(bindings, at(12), confidence))
    }

    @Test
    fun confidenceFloorSkipsAndMovesNextUp() {
        val bindings = listOf(
            RowBinding("a", "A", "cards", PrioritySchedule(1), confidenceFloor = 0.6),
            RowBinding("b", "B", "cards", PrioritySchedule(2)),
            RowBinding("c", "C", "cards", PrioritySchedule(3)),
        )
        val confidence = mapOf("a" to Confidence(0.5))
        assertEquals(listOf("b", "c"), rowsAt(bindings, at(12), confidence))
    }

    @Test
    fun titlesOrderbyConfidenceDescending() {
        val bindings = listOf(RowBinding("a", "A", "cards", PrioritySchedule(1)))
        val confidence = mapOf("a" to Confidence(0.5, mapOf("t1" to 0.2, "t2" to 0.9, "t3" to 0.5)))
        val result = RowFiller.fill(Layout(1), bindings, confidence, at(12))
        assertEquals(listOf("t2", "t3", "t1"), result.rows[0].titles)
    }

    @Test
    fun windowCrossingMidnightMatchesBothSides() {
        val schedule = PrioritySchedule(5, listOf(rule(DayOfWeek.entries.toSet(), LocalTime.of(22, 0) to LocalTime.of(2, 0), 1)))
        assertEquals(1, RowFiller.priorityAt(schedule, at(23, 30)))
        assertEquals(1, RowFiller.priorityAt(schedule, at(1, 30)))
        assertEquals(5, RowFiller.priorityAt(schedule, at(3, 0)))
        assertEquals(5, RowFiller.priorityAt(schedule, at(21, 59)))
    }

    @Test
    fun switchedOffBindingIsUnused() {
        val bindings = listOf(
            RowBinding("a", "A", "cards", PrioritySchedule(1, listOf(rule(DayOfWeek.entries.toSet(), morning, null)))),
            RowBinding("b", "B", "cards", PrioritySchedule(2)),
        )
        val result = RowFiller.fill(Layout(2), bindings, emptyMap(), at(7))
        assertEquals(listOf("b"), result.rows.map { it.binding.id })
        assertEquals(listOf("a"), result.unused.map { it.id })
    }

    @Test
    fun daylightSavingSpringForwardGapIsResolvedToLocalTime() {
        val zone = ZoneId.of("America/New_York")
        val schedule = PrioritySchedule(5, listOf(rule(DayOfWeek.entries.toSet(), LocalTime.of(1, 0) to LocalTime.of(3, 0), 1)))
        // 02:30 does not exist on 2026-03-08; java.time moves it to 03:30, outside the window.
        val gap = ZonedDateTime.of(2026, 3, 8, 2, 30, 0, 0, zone)
        assertEquals(5, RowFiller.priorityAt(schedule, gap))
        val before = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, zone)
        assertEquals(1, RowFiller.priorityAt(schedule, before))
    }

    @Test
    fun daylightSavingFallBackAmbiguityUsesLocalTime() {
        val zone = ZoneId.of("America/New_York")
        val schedule = PrioritySchedule(5, listOf(rule(DayOfWeek.entries.toSet(), LocalTime.of(1, 0) to LocalTime.of(2, 0), 1)))
        val instant = ZonedDateTime.of(2026, 11, 1, 1, 30, 0, 0, zone).toInstant()
        val earlier = instant.atZone(zone).withEarlierOffsetAtOverlap()
        val later = instant.atZone(zone).withLaterOffsetAtOverlap()
        assertEquals(1, RowFiller.priorityAt(schedule, earlier))
        assertEquals(1, RowFiller.priorityAt(schedule, later))
    }
}
