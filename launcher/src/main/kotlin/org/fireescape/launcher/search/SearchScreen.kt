package org.fireescape.launcher.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.fireescape.launcher.HomeTheme
import org.fireescape.launcher.HomeTile
import org.fireescape.launcher.Tile
import org.fireescape.plugin.availability.WatchOption
import org.fireescape.plugin.catalog.CatalogTitle

/** On-screen keyboard rows; every key is reachable with the D-pad and Select. */
val keyRows = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
    listOf("z", "x", "c", "v", "b", "n", "m"),
    listOf("space", "delete", "clear"),
)

private fun keyLabel(key: String): String = when (key) {
    "space" -> "Space"
    "delete" -> "Del"
    "clear" -> "Clear"
    else -> key
}

/**
 * Search over every enabled catalog provider (M2.4). The query is typed on an
 * on-screen keyboard with the D-pad and Select; results from all providers are merged
 * by the launcher and shown as one row.
 */
@Composable
fun SearchScreen(
    query: String,
    results: List<CatalogTitle>,
    onKey: (String) -> Unit,
    selected: CatalogTitle? = null,
    options: List<WatchOption> = emptyList(),
    onSelect: (CatalogTitle) -> Unit = {},
    onWatch: (WatchOption) -> Unit = {},
    theme: HomeTheme = HomeTheme.Default,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(theme.background)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Search", style = MaterialTheme.typography.displaySmall, color = theme.text)
        Text(
            query.ifBlank { "Type with the D-pad and Select." },
            modifier = Modifier.testTag("search_query"),
            style = MaterialTheme.typography.titleLarge,
            color = if (query.isBlank()) theme.muted else theme.text,
        )
        if (results.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                results.forEachIndexed { index, title ->
                    Tile(
                        tag = "result_$index",
                        tile = HomeTile(
                            label = title.title,
                            credit = buildString {
                                if (title.year > 0) append(title.year.toString())
                                append(" · ").append(title.kind)
                                if (title.credit.isNotBlank()) append(" · ").append(title.credit)
                            },
                            onClick = { onSelect(title) },
                        ),
                        theme = theme,
                    )
                }
            }
        } else if (query.isNotBlank()) {
            Text(
                "No matches.",
                modifier = Modifier.testTag("search_empty"),
                style = MaterialTheme.typography.bodyMedium,
                color = theme.muted,
            )
        }
        if (selected != null) {
            Text(
                "Watch: ${selected.title}",
                modifier = Modifier.testTag("watch_title"),
                style = MaterialTheme.typography.titleMedium,
                color = theme.text,
            )
            if (options.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    options.forEachIndexed { index, option ->
                        Tile(
                            tag = "watch_$index",
                            tile = HomeTile(
                                label = option.service,
                                credit = option.kind,
                                onClick = { onWatch(option) },
                            ),
                            theme = theme,
                        )
                    }
                }
            } else {
                Text(
                    "No ways to watch found.",
                    modifier = Modifier.testTag("watch_empty"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.muted,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keyRows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key -> SearchKey(key, onKey, theme) }
                }
            }
        }
    }
}

@Composable
private fun SearchKey(label: String, onKey: (String) -> Unit, theme: HomeTheme) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .testTag("key_$label")
            .width(if (label.length > 1) 96.dp else 56.dp)
            .height(48.dp)
            .background(theme.surface, RoundedCornerShape(8.dp))
            .border(
                width = if (focused) 4.dp else 0.dp,
                color = if (focused) theme.accent else androidx.compose.ui.graphics.Color.Transparent,
                shape = RoundedCornerShape(8.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                val isSelect = event.key == Key.Enter || event.key == Key.NumPadEnter ||
                    event.key == Key.DirectionCenter
                when {
                    !isSelect -> false
                    event.type == KeyEventType.KeyDown -> true
                    else -> {
                        onKey(label)
                        true
                    }
                }
            }
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            keyLabel(label),
            color = theme.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
