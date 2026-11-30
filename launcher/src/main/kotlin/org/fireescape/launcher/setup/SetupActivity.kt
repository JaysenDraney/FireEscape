package org.fireescape.launcher.setup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fireescape.launcher.MainActivity
import org.fireescape.launcher.packs.ThemeManager
import org.fireescape.launcher.rows.ScheduleStore
import org.fireescape.launcher.rows.SetupCodec
import org.fireescape.launcher.rows.SetupFile
import org.fireescape.launcher.settings.SettingsStore
import java.io.File

/**
 * Setup export and import (M2.9). Export writes one JSON file; import reads it back
 * after validating it against the published schema rules. An invalid file is rejected
 * with a message and leaves the current setup untouched.
 */
class SetupActivity : ComponentActivity() {
    private var status by mutableStateOf(
        "Export writes fireescape-setup.json; import reads it back.",
    )
    private lateinit var scheduleStore: ScheduleStore
    private lateinit var themes: ThemeManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(File(filesDir, "settings.properties"))
        scheduleStore = ScheduleStore(settings)
        themes = ThemeManager(this, settings)
        setContent {
            SetupScreen(status = status, onExport = ::export, onImport = ::import)
        }
    }

    private fun exportFile() = File(getExternalFilesDir(null) ?: filesDir, "fireescape-setup.json")

    private fun export() {
        runCatching {
            val file = SetupFile(MainActivity.currentPackId, scheduleStore.setups(), scheduleStore.overrides())
            exportFile().writeText(SetupCodec.encode(file))
        }.onSuccess {
            status = "Exported to ${exportFile().absolutePath}"
        }.onFailure {
            status = "Export failed: ${it.message}"
        }
    }

    private fun import() {
        runCatching {
            val file = SetupCodec.decode(exportFile().readText())
            scheduleStore.saveSetups(file.setups)
            scheduleStore.saveOverrides(file.overrides)
            file
        }.onSuccess { file ->
            val pack = themes.select(file.packId)
            status = if (pack == null) {
                "Imported setup (pack '${file.packId}' not found, kept current theme)"
            } else {
                "Imported setup"
            }
        }.onFailure {
            // The current setup stays exactly as it was.
            status = "Import failed: ${it.message}"
        }
    }
}
