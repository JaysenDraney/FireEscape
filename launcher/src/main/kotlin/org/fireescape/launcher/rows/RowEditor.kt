package org.fireescape.launcher.rows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.fireescape.model.RowBinding
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * The row editor opened by long-pressing Select on a row (M2.2). Everything is
 * reachable with D-pad and Select; Back closes it. Settings: source (manual
 * override), priority, confidence floor, move, hide, and the time scrubber.
 */
@Composable
fun RowEditor(
    rowLabel: String,
    slots: List<String>,
    pinnedId: String?,
    priority: Int?,
    floor: Double?,
    hidden: Boolean,
    scrubTime: ZonedDateTime,
    previewLabels: List<String>,
    onPin: (String) -> Unit,
    onPriorityChange: (Int?) -> Unit,
    onFloorChange: (Double?) -> Unit,
    onToggleHidden: () -> Unit,
    onMove: (Int) -> Unit,
    onScrubMinutes: (Int) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0000000))
            .verticalScroll(rememberScrollState())
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Edit row: $rowLabel",
            modifier = Modifier.testTag("row_editor"),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )
        if (pinnedId != null) {
            Text(
                "Manual override active — lasts until the next schedule change",
                modifier = Modifier.testTag("override_active"),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE0A83C),
            )
        }

        Text("Source", style = MaterialTheme.typography.titleSmall, color = Color.White)
        slots.forEach { slot ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    slot,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                )
                Button(
                    onClick = { onPin(slot) },
                    modifier = Modifier.testTag("pin_$slot"),
                ) {
                    Text(if (pinnedId == slot) "Unpin" else "Pin here")
                }
            }
        }

        Text("Priority", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Button(onClick = { onPriorityChange(stepDown(priority)) }, modifier = Modifier.testTag("prio_minus")) { Text("−") }
            Text(
                priority?.toString() ?: "Off",
                modifier = Modifier.testTag("prio_value"),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
            Button(onClick = { onPriorityChange(stepUp(priority)) }, modifier = Modifier.testTag("prio_plus")) { Text("+") }
        }

        Text("Confidence floor", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Button(onClick = { onFloorChange(stepFloorDown(floor)) }, modifier = Modifier.testTag("floor_minus")) { Text("−") }
            Text(
                floor?.let { "%.1f".format(it) } ?: "none",
                modifier = Modifier.testTag("floor_value"),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
            Button(onClick = { onFloorChange(stepFloorUp(floor)) }, modifier = Modifier.testTag("floor_plus")) { Text("+") }
        }

        Text("Position", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { onMove(-1) }, modifier = Modifier.testTag("move_up")) { Text("Move up") }
            Button(onClick = { onMove(1) }, modifier = Modifier.testTag("move_down")) { Text("Move down") }
            Button(onClick = onToggleHidden, modifier = Modifier.testTag("hide_toggle")) {
                Text(if (hidden) "Show row" else "Hide row")
            }
        }

        Text("Time scrubber", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Button(onClick = { onScrubMinutes(-30) }, modifier = Modifier.testTag("scrub_minus")) { Text("−") }
            Text(
                scrubTime.format(DateTimeFormatter.ofPattern("EEE HH:mm")),
                modifier = Modifier.testTag("scrub_time"),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
            Button(onClick = { onScrubMinutes(30) }, modifier = Modifier.testTag("scrub_plus")) { Text("+") }
        }
        Text(
            previewLabels.joinToString("  /  ").ifEmpty { "no rows" },
            modifier = Modifier.testTag("scrub_preview"),
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB8C2CC),
        )

        Button(onClick = onClose, modifier = Modifier.testTag("editor_done")) { Text("Done") }
    }
}

/** Priority steps: 1..9, plus Off (null). Minus from 1 goes to Off, from Off to 9. */
fun stepDown(priority: Int?): Int? = when (priority) {
    null -> 9
    1 -> null
    else -> priority - 1
}

fun stepUp(priority: Int?): Int? = when (priority) {
    null -> 1
    9 -> null
    else -> priority + 1
}

/** Floor steps: none, then 0.1..1.0. */
fun stepFloorDown(floor: Double?): Double? = when {
    floor == null -> 1.0
    floor <= 0.15 -> null
    else -> floor - 0.1
}

fun stepFloorUp(floor: Double?): Double? = when {
    floor == null -> 0.1
    floor >= 0.95 -> null
    else -> floor + 0.1
}
