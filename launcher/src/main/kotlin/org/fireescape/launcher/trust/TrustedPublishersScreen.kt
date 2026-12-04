package org.fireescape.launcher.trust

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.fireescape.launcher.HomeTheme
import org.fireescape.launcher.HomeTile
import org.fireescape.launcher.Tile
import org.fireescape.model.DataHandover
import org.fireescape.model.TrustedPublisher
import org.fireescape.model.TrustedPublisherPolicy

/**
 * Manage trusted publishers (M3.1): the list of signing keys the user trusts, each with a
 * deliberate Remove action, plus the entry points to add a publisher and view the data log.
 * D-pad and Select only.
 */
@Composable
fun TrustedPublishersScreen(
    publishers: List<TrustedPublisher>,
    onAddClick: (() -> Unit)?,
    onRemove: (String) -> Unit,
    onOpenLog: () -> Unit,
    theme: HomeTheme = HomeTheme.Default,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(theme.background)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Trusted publishers", style = MaterialTheme.typography.displaySmall, color = theme.text)
        Text(
            "An external recommendation provider runs only while its publisher is on this list. " +
                "Removing a publisher disables every provider it signs.",
            style = MaterialTheme.typography.bodyMedium,
            color = theme.muted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (onAddClick != null) {
                Tile(
                    tag = "publisher_add",
                    tile = HomeTile(label = "Add publisher", onClick = onAddClick),
                    theme = theme,
                )
            }
            Tile(
                tag = "open_data_log",
                tile = HomeTile(label = "View data log", onClick = onOpenLog),
                theme = theme,
            )
        }
        if (publishers.isEmpty()) {
            Text(
                "No trusted publishers yet.",
                modifier = Modifier.testTag("no_publishers"),
                style = MaterialTheme.typography.bodyMedium,
                color = theme.muted,
            )
        }
        publishers.forEachIndexed { index, publisher ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(publisher.name, style = MaterialTheme.typography.bodyLarge, color = theme.text)
                    Text(publisher.sourceUrl, style = MaterialTheme.typography.bodyMedium, color = theme.muted)
                    Text(
                        TrustedPublisherPolicy.formatFingerprint(publisher.fingerprint),
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.muted,
                    )
                }
                Button(
                    onClick = { onRemove(publisher.fingerprint) },
                    modifier = Modifier.testTag("publisher_remove_$index"),
                ) { Text("Remove") }
            }
        }
    }
}

/**
 * The deliberate confirmation screen shown before a publisher is trusted. It names the
 * publisher, lists plainly what its external providers could receive, and warns that
 * removing the publisher later disables them. D-pad and Select only.
 */
@Composable
fun AddPublisherScreen(
    candidate: TrustedPublisher,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    theme: HomeTheme = HomeTheme.Default,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(theme.background)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Trust this publisher?", style = MaterialTheme.typography.displaySmall, color = theme.text)
        Text(candidate.name, style = MaterialTheme.typography.headlineSmall, color = theme.text)
        Text(candidate.sourceUrl, style = MaterialTheme.typography.bodyMedium, color = theme.muted)
        Text(
            TrustedPublisherPolicy.formatFingerprint(candidate.fingerprint),
            modifier = Modifier.testTag("publisher_fingerprint"),
            style = MaterialTheme.typography.bodySmall,
            color = theme.muted,
        )
        Text(
            "What this publisher could receive",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = theme.text,
        )
        TrustedPublisherPolicy.possibleDataForPublisher().forEach { item ->
            Text(
                "\u2022  $item",
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = theme.muted,
            )
        }
        Text(
            "Removing this publisher later disables its providers.",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = theme.muted,
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Tile(
                tag = "publisher_confirm",
                tile = HomeTile(label = "Trust publisher", onClick = onConfirm),
                theme = theme,
            )
            Tile(
                tag = "publisher_cancel",
                tile = HomeTile(label = "Cancel", onClick = onCancel),
                theme = theme,
            )
        }
    }
}

/**
 * The data handover log (M3.1): every time data was handed to a provider, newest first,
 * naming the provider, the data level and the time. D-pad and Select only.
 */
@Composable
fun DataLogScreen(
    entries: List<DataHandover>,
    onBack: () -> Unit,
    theme: HomeTheme = HomeTheme.Default,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(theme.background)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Data handover log", style = MaterialTheme.typography.displaySmall, color = theme.text)
        Text(
            "Every time data was handed to a provider: which provider, which data level, and when.",
            style = MaterialTheme.typography.bodyMedium,
            color = theme.muted,
        )
        Tile(
            tag = "data_log_back",
            tile = HomeTile(label = "Back", onClick = onBack),
            theme = theme,
        )
        if (entries.isEmpty()) {
            Text(
                "No data handovers recorded yet.",
                modifier = Modifier.testTag("no_handovers"),
                style = MaterialTheme.typography.bodyMedium,
                color = theme.muted,
            )
        }
        entries.forEachIndexed { index, entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("handover_$index"),
            ) {
                Text(entry.providerName, style = MaterialTheme.typography.bodyLarge, color = theme.text)
                Text(entry.providerPackage, style = MaterialTheme.typography.bodySmall, color = theme.muted)
                Text(entry.dataLevel.name, style = MaterialTheme.typography.bodySmall, color = theme.muted)
                Text(entry.timestampIso, style = MaterialTheme.typography.bodySmall, color = theme.muted)
            }
        }
    }
}
