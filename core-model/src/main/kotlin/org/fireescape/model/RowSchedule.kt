package org.fireescape.model

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/** One schedule rule: on these days, in this window, use this priority (null = off). */
data class ScheduleRule(
    val days: Set<DayOfWeek>,
    val from: LocalTime,
    /** Exclusive. A window with to <= from crosses midnight. */
    val to: LocalTime,
    val priority: Int?,
)

/** A default priority plus rules; the first matching rule wins. */
data class PrioritySchedule(val defaultPriority: Int?, val rules: List<ScheduleRule> = emptyList())

/** A source bound to the home screen: label, slot kind, schedule, optional confidence floor. */
data class RowBinding(
    val id: String,
    val label: String,
    val slotKind: String,
    val schedule: PrioritySchedule,
    val confidenceFloor: Double? = null,
)

/** rowCount -1 means unlimited rows. */
data class Layout(val rowCount: Int, val heroSlot: Boolean = false)

/** A provider's confidence: for the row, and optionally per title. */
data class Confidence(val row: Double, val titles: Map<String, Double> = emptyMap())

data class FilledRow(
    val binding: RowBinding,
    val priority: Int,
    val confidence: Double,
    val titles: List<String>,
)

data class FillResult(val rows: List<FilledRow>, val unused: List<RowBinding>)

/**
 * Fills rows from bindings in priority order (M2.1). Confidence only skips rows below
 * a floor, breaks priority ties and orders titles; it never outranks priority.
 * Bindings below the last row are unused and must not be asked for anything.
 */
object RowFiller {

    /** The priority in effect at [at]; null when the binding is switched off. */
    fun priorityAt(schedule: PrioritySchedule, at: ZonedDateTime): Int? {
        val day = at.dayOfWeek
        val time = at.toLocalTime()
        for (rule in schedule.rules) {
            if (day !in rule.days) continue
            val inWindow = if (rule.to > rule.from) {
                time >= rule.from && time < rule.to
            } else {
                time >= rule.from || time < rule.to
            }
            if (inWindow) return rule.priority
        }
        return schedule.defaultPriority
    }

    fun fill(
        layout: Layout,
        bindings: List<RowBinding>,
        confidence: Map<String, Confidence>,
        at: ZonedDateTime,
    ): FillResult {
        val active = bindings.mapNotNull { binding ->
            val priority = priorityAt(binding.schedule, at) ?: return@mapNotNull null
            val rowConfidence = confidence[binding.id]?.row ?: 0.0
            if (binding.confidenceFloor != null && rowConfidence < binding.confidenceFloor) {
                return@mapNotNull null
            }
            Active(binding, priority, rowConfidence)
        }.sortedWith(compareBy({ it.priority }, { -it.confidence }))

        val capacity = if (layout.rowCount < 0) active.size else layout.rowCount
        val used = active.take(capacity)
        val usedIds = used.map { it.binding.id }.toSet()
        val rows = used.map { entry ->
            FilledRow(
                binding = entry.binding,
                priority = entry.priority,
                confidence = entry.confidence,
                titles = confidence[entry.binding.id]?.titles?.entries
                    ?.sortedByDescending { it.value }?.map { it.key } ?: emptyList(),
            )
        }
        return FillResult(rows, bindings.filter { it.id !in usedIds })
    }

    private data class Active(val binding: RowBinding, val priority: Int, val confidence: Double)
}
