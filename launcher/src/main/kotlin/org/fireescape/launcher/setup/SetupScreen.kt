package org.fireescape.launcher.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.fireescape.launcher.HomeTheme
import org.fireescape.launcher.HomeTile
import org.fireescape.launcher.Tile

/**
 * Setup export and import (M2.9): one portable file with the whole row setup,
 * editable on a PC or phone against the published JSON Schema.
 */
@Composable
fun SetupScreen(
    status: String,
    onExport: () -> Unit,
    onImport: () -> Unit,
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
        Text("Setup", style = MaterialTheme.typography.displaySmall, color = theme.text)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Tile(
                tag = "setup_export",
                tile = HomeTile(label = "Export setup", onClick = onExport),
                theme = theme,
            )
            Tile(
                tag = "setup_import",
                tile = HomeTile(label = "Import setup", onClick = onImport),
                theme = theme,
            )
        }
        Text(
            status,
            modifier = Modifier.testTag("setup_status"),
            style = MaterialTheme.typography.bodyMedium,
            color = theme.muted,
        )
    }
}
