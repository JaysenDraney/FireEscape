package org.fireescape.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.FileDescriptorDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fireescape.launcher.apps.AppEntry
import org.fireescape.launcher.apps.InstalledApps
import org.fireescape.launcher.packs.ThemeManager
import org.fireescape.launcher.plugin.PluginHost
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.Layout
import org.fireescape.model.PrioritySchedule
import org.fireescape.model.RowBinding
import org.fireescape.model.RowFiller
import org.fireescape.model.RowSlot
import org.fireescape.plugin.launchsource.ILaunchSource
import org.fireescape.plugin.launchsource.LaunchSourceContract
import org.fireescape.plugin.wallpaper.IWallpaper
import org.fireescape.plugin.wallpaper.WallpaperContract
import java.io.File
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var pluginShelves by mutableStateOf<List<Shelf>>(emptyList())
    private var theme by mutableStateOf(HomeTheme.Default)
    private var packRows by mutableStateOf<List<RowSlot>>(emptyList())
    private var wallpaperImage by mutableStateOf<ImageBitmap?>(null)
    private var wallpaperPlayer by mutableStateOf<Player?>(null)
    private var wallpaperPfd: ParcelFileDescriptor? = null
    private var wallpaperPackage: String? = null
    private var askLimit by mutableStateOf(2)
    private lateinit var host: PluginHost
    private lateinit var themes: ThemeManager

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Installs and removals refresh the rows and wallpaper without a restart.
            apps = InstalledApps.load(packageManager, packageName)
            reloadPluginShelves()
            reloadWallpaper()
        }
    }

    private val themeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getStringExtra(EXTRA_PACK) ?: return
            // Invalid or unknown packs are rejected; the current theme stays.
            themes.select(id)?.let { applyTheme(it) }
        }
    }

    private val wallpaperReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            reloadWallpaper(intent.getStringExtra(EXTRA_MEDIA))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Home is the root of the task: Back never leaves the launcher.
        onBackPressedDispatcher.addCallback(this) {}
        host = PluginHost(this)
        host.onDisconnected = { component ->
            // A wallpaper provider that dies takes its wallpaper with it.
            if (component.packageName == wallpaperPackage) clearWallpaper("fallback")
        }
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
        registerReceiver(wallpaperReceiver, IntentFilter(ACTION_SELECT_WALLPAPER), Context.RECEIVER_EXPORTED)
        reloadPluginShelves()
        reloadWallpaper()
        setContent {
            HomeScreen(
                shelves = orderedShelves(),
                theme = theme,
                wallpaperImage = wallpaperImage,
                wallpaperPlayer = wallpaperPlayer,
                onNearEnd = { askLimit += 2 },
            )
        }
    }

    private fun reloadWallpaper(mediaId: String? = null) {
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { loadWallpaper(mediaId) }
            clearWallpaper(loaded?.kind ?: "fallback")
            if (loaded == null) return@launch
            wallpaperPfd = loaded.pfd
            if (loaded.image != null) {
                wallpaperImage = loaded.image
            } else if (loaded.pfd != null) {
                val player = ExoPlayer.Builder(this@MainActivity)
                    .setMediaSourceFactory(
                        ProgressiveMediaSource.Factory(
                            DataSource.Factory {
                                FileDescriptorDataSource(loaded.pfd.fileDescriptor, 0, loaded.pfd.statSize)
                            },
                        ),
                    )
                    .build()
                player.repeatMode = Player.REPEAT_MODE_ONE
                player.playWhenReady = true
                player.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        // A failed provider falls back to the theme background.
                        clearWallpaper("fallback")
                    }
                })
                player.setMediaItem(MediaItem.fromUri("fd://wallpaper"))
                player.prepare()
                wallpaperPlayer = player
            }
            wallpaperKind = loaded.kind
        }
    }

    private class LoadedWallpaper(
        val kind: String,
        val image: ImageBitmap?,
        val pfd: ParcelFileDescriptor?,
    )

    /** Reads one media item from a wallpaper plugin; null when nothing usable answers. */
    private fun loadWallpaper(mediaId: String?): LoadedWallpaper? {
        val plugins = host.discover()
            .filter { it.descriptor.api == WallpaperContract.API && it.compatible }
        val plugin = plugins.firstOrNull { it.descriptor.serviceClassName.endsWith(".ReferenceWallpaperService") }
            ?: plugins.firstOrNull()
            ?: return null
        if (!host.bind(plugin)) return null
        return try {
            val items = WallpaperContract.validateMedia(
                host.call(plugin) { IWallpaper.Stub.asInterface(it).media() },
            )
            val item = items.firstOrNull { it.id == mediaId } ?: items.firstOrNull() ?: return null
            val pfd = host.call(plugin) { IWallpaper.Stub.asInterface(it).openMedia(item.id) }
                ?: return null
            wallpaperPackage = plugin.descriptor.packageName
            if (item.kind == "still") {
                val bitmap = BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                pfd.close()
                if (bitmap == null) null else LoadedWallpaper("still", bitmap.asImageBitmap(), null)
            } else {
                LoadedWallpaper("video", null, pfd)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun clearWallpaper(kind: String) {
        wallpaperPlayer?.release()
        wallpaperPlayer = null
        wallpaperImage = null
        wallpaperPfd?.close()
        wallpaperPfd = null
        wallpaperKind = kind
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
        // M2.1: row slots become bindings; the core engine orders them by priority.
        val bindings = packRows.mapIndexed { index, row ->
            RowBinding(row.slot, row.slot, row.slot, PrioritySchedule(index + 1))
        }
        val filled = RowFiller.fill(Layout(askLimit), bindings, emptyMap(), ZonedDateTime.now())
        return filled.rows.mapNotNull { row ->
            when (row.binding.id) {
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
        unregisterReceiver(wallpaperReceiver)
        clearWallpaper("none")
        host.shutdown()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SELECT_THEME = "org.fireescape.launcher.SELECT_THEME"
        const val EXTRA_PACK = "pack"
        const val ACTION_SELECT_WALLPAPER = "org.fireescape.launcher.SELECT_WALLPAPER"
        const val EXTRA_MEDIA = "media"

        /** The pack currently applied; readable by tests to prove live switching. */
        @Volatile
        var currentPackId: String = "dark-default"

        /** none | still | video | fallback; readable by tests. */
        @Volatile
        var wallpaperKind: String = "none"
    }
}
