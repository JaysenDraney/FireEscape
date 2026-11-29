package org.fireescape.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fireescape.launcher.apps.AppEntry
import org.fireescape.launcher.apps.InstalledApps
import org.fireescape.launcher.packs.ThemeManager
import org.fireescape.launcher.plugin.PluginHost
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.RowSlot
import org.fireescape.plugin.launchsource.ILaunchSource
import org.fireescape.plugin.launchsource.LaunchSourceContract
import java.io.File

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var pluginShelves by mutableStateOf<List<Shelf>>(emptyList())
    private var theme by mutableStateOf(HomeTheme.Default)
    private var packRows by mutableStateOf<List<RowSlot>>(emptyList())
    private lateinit var host: PluginHost
    private lateinit var themes: ThemeManager

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Installs and removals refresh the rows without a restart.
            apps = InstalledApps.load(packageManager, packageName)
            reloadPluginShelves()
        }
    }

    private val themeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getStringExtra(EXTRA_PACK) ?: return
            // Invalid or unknown packs are rejected; the current theme stays.
            themes.select(id)?.let { applyTheme(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Home is the root of the task: Back never leaves the launcher.
        onBackPressedDispatcher.addCallback(this) {}
        host = PluginHost(this)
        themes = ThemeManager(this, SettingsStore(File(filesDir, "settings.properties")))
        apps = InstalledApps.load(packageManager, packageName)
        applyTheme(themes.current())
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
        registerReceiver(themeReceiver, IntentFilter(ACTION_SELECT_THEME), Context.RECEIVER_EXPORTED)
        reloadPluginShelves()
        setContent {
            HomeScreen(shelves = orderedShelves(), theme = theme)
        }
    }

    /** Pack row slots order the shelves; unknown slots are skipped. */
    private fun orderedShelves(): List<Shelf> {
        val appsShelf = Shelf(
            title = "Apps",
            tiles = apps.map { entry ->
                HomeTile(
                    label = entry.label,
                    image = entry.banner ?: entry.icon,
                    onClick = { launch(entry) },
                    tag = "app_${entry.packageName}",
                )
            },
        )
        if (packRows.isEmpty()) return listOf(appsShelf) + pluginShelves
        return packRows.mapNotNull { row ->
            when (row.slot) {
                "apps" -> appsShelf
                "launchsource" -> pluginShelves.firstOrNull()
                else -> null
            }
        }.ifEmpty { listOf(appsShelf) + pluginShelves }
    }

    private fun applyTheme(loaded: ThemeManager.Loaded) {
        theme = HomeTheme.from(loaded.pack, loaded.image)
        packRows = loaded.pack.rows
        currentPackId = loaded.pack.id
    }

    private fun reloadPluginShelves() {
        lifecycleScope.launch {
            pluginShelves = withContext(Dispatchers.IO) { loadLaunchSourceShelves() }
        }
    }

    /** Launch-source plugins become shelves; a bad source is skipped, never fatal. */
    private fun loadLaunchSourceShelves(): List<Shelf> =
        host.discover()
            .filter { it.descriptor.api == LaunchSourceContract.API && it.compatible }
            .mapNotNull { plugin ->
                if (!host.bind(plugin)) return@mapNotNull null
                try {
                    val items = host.call(plugin) { ILaunchSource.Stub.asInterface(it).items() }
                    val valid = LaunchSourceContract.validateItems(items)
                    if (valid.isEmpty()) return@mapNotNull null
                    Shelf(
                        title = plugin.descriptor.displayName,
                        tiles = valid.map { item ->
                            HomeTile(
                                label = item.label,
                                tag = "ls_${plugin.descriptor.packageName}_${item.id}",
                                // The intent is fetched and started only on user selection;
                                // the foreground launcher starts it (background plugins may not).
                                onClick = {
                                    lifecycleScope.launch {
                                        try {
                                            val intent = withContext(Dispatchers.IO) {
                                                host.call(plugin) {
                                                    ILaunchSource.Stub.asInterface(it).intentFor(item.id)
                                                }
                                            }
                                            if (intent != null) {
                                                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            }
                                        } catch (e: Exception) {
                                            android.util.Log.w("FireEscape", "launch-source open failed", e)
                                        }
                                    }
                                },
                            )
                        },
                    )
                } catch (e: Exception) {
                    null
                }
            }

    private fun launch(entry: AppEntry) {
        startActivity(
            Intent().setComponent(entry.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun onDestroy() {
        unregisterReceiver(packageReceiver)
        unregisterReceiver(themeReceiver)
        host.shutdown()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SELECT_THEME = "org.fireescape.launcher.SELECT_THEME"
        const val EXTRA_PACK = "pack"

        /** The pack currently applied; readable by tests to prove live switching. */
        @Volatile
        var currentPackId: String = "dark-default"
    }
}
