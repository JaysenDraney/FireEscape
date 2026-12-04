package org.fireescape.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.KeyEvent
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fireescape.launcher.apps.AppEntry
import org.fireescape.launcher.apps.InstalledApps
import org.fireescape.launcher.packs.ThemeManager
import org.fireescape.launcher.plugin.GrantStore
import org.fireescape.launcher.plugin.PluginHost
import org.fireescape.launcher.rows.RowEditor
import org.fireescape.launcher.rows.RowSetup
import org.fireescape.launcher.rows.ScheduleStore
import org.fireescape.launcher.search.SearchActivity
import org.fireescape.launcher.setup.SetupActivity
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.launcher.trust.DataLogStore
import org.fireescape.launcher.trust.TrustedPublisherStore
import org.fireescape.model.Layout
import org.fireescape.model.IdlePolicy
import org.fireescape.model.OverridePolicy
import org.fireescape.model.PermissionBroker
import org.fireescape.model.PrioritySchedule
import org.fireescape.model.RowBinding
import org.fireescape.model.RowFiller
import org.fireescape.model.RowOverride
import org.fireescape.model.RowSlot
import org.fireescape.plugin.contentrows.ContentRowsContract
import org.fireescape.plugin.contentrows.IContentRows
import org.fireescape.plugin.idle.IIdle
import org.fireescape.plugin.idle.IdleContract
import org.fireescape.plugin.launchsource.ILaunchSource
import org.fireescape.plugin.launchsource.LaunchSourceContract
import org.fireescape.plugin.recommendation.IRecommendation
import org.fireescape.plugin.recommendation.Proposal
import org.fireescape.plugin.recommendation.RecommendationContract
import org.fireescape.plugin.recommendation.RecommendationRequest
import org.fireescape.plugin.wallpaper.IWallpaper
import org.fireescape.plugin.wallpaper.WallpaperContract
import org.fireescape.plugin.widget.IWidget
import org.fireescape.plugin.widget.WidgetContract
import java.io.File
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var pluginShelves by mutableStateOf<List<Shelf>>(emptyList())
    private var contentShelves by mutableStateOf<List<Shelf>>(emptyList())
    private var proposals by mutableStateOf<List<Proposal>>(emptyList())
    private var heroBackdrop by mutableStateOf<ImageBitmap?>(null)
    private var widgetChips by mutableStateOf<List<WidgetChip>>(emptyList())
    private val widgetValues = LinkedHashMap<String, WidgetChip>()
    private var idle by mutableStateOf<IdleContent?>(null)
    private var consumeIdleExitUp = false

    @Volatile
    private var lastInputMs = SystemClock.uptimeMillis()
    private var theme by mutableStateOf(HomeTheme.Default)
    private var packRows by mutableStateOf<List<RowSlot>>(emptyList())
    private var wallpaperImage by mutableStateOf<ImageBitmap?>(null)
    private var wallpaperPlayer by mutableStateOf<Player?>(null)
    private var wallpaperPfd: ParcelFileDescriptor? = null
    private var wallpaperPackage: String? = null
    private var askLimit by mutableStateOf(2)
    private var editorRow by mutableStateOf<Int?>(null)
    private var scrubTime by mutableStateOf(ZonedDateTime.now())
    private var setupVersion by mutableStateOf(0)
    private lateinit var host: PluginHost
    private lateinit var themes: ThemeManager
    private lateinit var scheduleStore: ScheduleStore
    private lateinit var grantStore: GrantStore
    private lateinit var trustedPublisherStore: TrustedPublisherStore
    private lateinit var dataLogStore: DataLogStore

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Installs and removals refresh the rows and wallpaper without a restart.
            apps = InstalledApps.load(packageManager, packageName)
            reloadPluginShelves()
            reloadContentShelves()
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

    /** Test and debug seam: enter the idle screen without waiting for the timeout. */
    private val forceIdleReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            enterIdle()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Home is the root of the task: Back closes the row editor, never leaves.
        onBackPressedDispatcher.addCallback(this) { editorRow = null }
        host = PluginHost(this)
        host.onDisconnected = { component ->
            // A wallpaper provider that dies takes its wallpaper with it.
            if (component.packageName == wallpaperPackage) clearWallpaper("fallback")
        }
        val settings = SettingsStore(File(filesDir, "settings.properties"))
        themes = ThemeManager(this, settings)
        scheduleStore = ScheduleStore(settings)
        grantStore = GrantStore(settings)
        trustedPublisherStore = TrustedPublisherStore(settings)
        dataLogStore = DataLogStore(File(filesDir, "data-log.json"))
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
        registerReceiver(forceIdleReceiver, IntentFilter(ACTION_FORCE_IDLE), Context.RECEIVER_EXPORTED)
        reloadPluginShelves()
        reloadContentShelves()
        reloadRecommendations()
        reloadWallpaper()
        startWidgetPolling()
        startIdleTimer()
        setContent {
            setupVersion // recompute the shelves when the schedule setup changes
            val editable = orderedShelves().mapIndexed { rowIndex, shelf ->
                shelf.copy(
                    tiles = shelf.tiles.map { tile ->
                        tile.copy(onLongClick = {
                            scrubTime = ZonedDateTime.now()
                            editorRow = rowIndex
                        })
                    },
                )
            }
            HomeScreen(
                shelves = listOf(searchShelf()) + forYouShelf() + editable,
                theme = theme,
                wallpaperImage = wallpaperImage,
                wallpaperPlayer = wallpaperPlayer,
                hero = heroSlot(),
                widgets = widgetChips,
                idle = idle,
                onIdleExit = { exitIdle() },
                onNearEnd = { askLimit += 2 },
            )
            editorRow?.let { row -> RowEditorOverlay(row) }
        }
    }

    /**
     * Any remote button leaves idle (M2.8). The button that leaves it is consumed, so
     * it never also activates a tile; focus stays where it was under the overlay.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        lastInputMs = SystemClock.uptimeMillis()
        if (idle != null && event.action == KeyEvent.ACTION_DOWN) {
            exitIdle()
            consumeIdleExitUp = true
            return true
        }
        if (consumeIdleExitUp && event.action == KeyEvent.ACTION_UP) {
            consumeIdleExitUp = false
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** Grants can change while the permission screen is in front; refresh on return. */
    override fun onResume() {
        super.onResume()
        reloadRecommendations()
        // The setup screen can switch the pack while this activity is behind it.
        applyTheme(themes.current())
    }

    @androidx.compose.runtime.Composable
    private fun RowEditorOverlay(row: Int) {
        val slots = currentSlots()
        if (row >= slots.size) return
        val slot = slots[row]
        val setup = setupFor(slot)
        val bindings = currentBindings()
        val preview = RowFiller.fill(Layout(-1), allBindings(), emptyMap(), scrubTime).rows
            .map { it.binding.label }
        RowEditor(
            rowLabel = slot,
            slots = slots,
            pinnedId = scheduleStore.overrides().firstOrNull { it.rowIndex == row }?.bindingId,
            priority = setup.defaultPriority,
            floor = setup.floor,
            hidden = setup.hidden,
            scrubTime = scrubTime,
            previewLabels = preview,
            onPin = { target -> togglePin(row, target, bindings) },
            onPriorityChange = { p -> updateSetup(slot) { it.copy(defaultPriority = p) } },
            onFloorChange = { f -> updateSetup(slot) { it.copy(floor = f) } },
            onToggleHidden = { updateSetup(slot) { it.copy(hidden = !it.hidden) } },
            onMove = { dir -> moveSetup(row, dir) },
            onScrubMinutes = { minutes -> scrubTime = scrubTime.plusMinutes(minutes.toLong()) },
            onClose = { editorRow = null },
        )
    }

    /** Slots in display order: saved setups first, then any new defaults. */
    private fun currentSlots(): List<String> {
        val saved = scheduleStore.setups().map { it.slot }
        val defaults = packRows.map { it.slot }
            .ifEmpty { listOf("apps", "launchsource", "content") }
        return (saved + defaults.filter { it !in saved }).distinct()
    }

    private fun setupFor(slot: String): RowSetup =
        scheduleStore.setups().firstOrNull { it.slot == slot }
            ?: RowSetup(slot, currentSlots().indexOf(slot) + 1, null, false)

    private fun updateSetup(slot: String, transform: (RowSetup) -> RowSetup) {
        val setups = currentSlots().map { setupFor(it) }.toMutableList()
        val index = setups.indexOfFirst { it.slot == slot }
        if (index < 0) return
        setups[index] = transform(setups[index])
        scheduleStore.saveSetups(setups)
        setupVersion++
    }

    private fun moveSetup(row: Int, direction: Int) {
        val setups = currentSlots().map { setupFor(it) }.toMutableList()
        val target = row + direction
        if (target < 0 || target >= setups.size) return
        val moved = setups[row]
        setups[row] = setups[target]
        setups[target] = moved
        scheduleStore.saveSetups(setups)
        editorRow = target
        setupVersion++
    }

    private fun togglePin(row: Int, slot: String, bindings: List<RowBinding>) {
        val signature = OverridePolicy.signature(
            bindings.map { it.id to RowFiller.priorityAt(it.schedule, ZonedDateTime.now()) },
        )
        val others = scheduleStore.overrides().filter { it.rowIndex != row }
        val current = scheduleStore.overrides().firstOrNull { it.rowIndex == row }
        val updated = if (current != null && current.bindingId == slot) {
            others
        } else {
            others + RowOverride(row, slot, signature)
        }
        scheduleStore.saveOverrides(updated)
        setupVersion++
    }

    /** Visible bindings with their stored schedules, in display order. */
    private fun currentBindings(): List<RowBinding> =
        currentSlots().mapNotNull { slot ->
            val setup = setupFor(slot)
            if (setup.hidden) return@mapNotNull null
            RowBinding(slot, slot, slot, PrioritySchedule(setup.defaultPriority ?: 1), setup.floor)
        }

    /** All bindings including hidden ones: what the scrubber previews. */
    private fun allBindings(): List<RowBinding> =
        currentSlots().mapIndexed { index, slot ->
            val setup = setupFor(slot)
            RowBinding(slot, slot, slot, PrioritySchedule(setup.defaultPriority ?: index + 1), setup.floor)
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

    /** System entries: search (M2.4) and setup export/import (M2.9). Not row slots. */
    private fun searchShelf() = Shelf(
        title = "System",
        tiles = listOf(
            HomeTile(
                label = "Search",
                tag = "search_entry",
                onClick = { startActivity(Intent(this, SearchActivity::class.java)) },
            ),
            HomeTile(
                label = "Setup",
                tag = "setup_entry",
                onClick = { startActivity(Intent(this, SetupActivity::class.java)) },
            ),
        ),
    )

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
        // M2.1/M2.2: slots become bindings; the core engine orders them by priority,
        // then valid manual overrides pin their binding into the chosen row.
        val shelfBySlot = buildMap {
            put("apps", appsShelf)
            pluginShelves.firstOrNull()?.let { put("launchsource", it) }
            contentShelves.firstOrNull()?.let { put("content", it) }
        }
        val bindings = currentBindings()
        val now = ZonedDateTime.now()
        val filled = RowFiller.fill(Layout(askLimit), bindings, emptyMap(), now)
        var order = filled.rows.map { it.binding.id }
        val signature = OverridePolicy.signature(
            bindings.map { it.id to RowFiller.priorityAt(it.schedule, now) },
        )
        scheduleStore.overrides()
            .filter { OverridePolicy.isStillValid(it, signature) && it.bindingId in shelfBySlot }
            .sortedBy { it.rowIndex }
            .forEach { override ->
                order = order.filter { it != override.bindingId }.toMutableList().also {
                    it.add(minOf(override.rowIndex, it.size), override.bindingId)
                }
            }
        return order.mapNotNull { shelfBySlot[it] }
    }

    private fun applyTheme(loaded: ThemeManager.Loaded) {
        theme = HomeTheme.from(loaded.pack, loaded.image)
        packRows = loaded.pack.rows
        currentPackId = loaded.pack.id
        setupVersion++
    }

    private fun reloadPluginShelves() {
        lifecycleScope.launch {
            pluginShelves = withContext(Dispatchers.IO) { loadLaunchSourceShelves() }
        }
    }

    private fun reloadContentShelves() {
        lifecycleScope.launch {
            contentShelves = withContext(Dispatchers.IO) { loadContentRowShelves() }
        }
    }

    /**
     * Content-rows plugins become shelves (M2.3). Cards carry required credit text and
     * the launcher displays it; card intents are fetched and started only when the user
     * selects a card. A bad provider is skipped, never fatal.
     */
    private fun loadContentRowShelves(): List<Shelf> {
        val locale = resources.configuration.locales.get(0).toLanguageTag()
        return host.discover()
            .filter { it.descriptor.api == ContentRowsContract.API && it.compatible }
            .mapNotNull { plugin ->
                if (!host.bind(plugin)) return@mapNotNull null
                try {
                    val cards = ContentRowsContract.validateCards(
                        host.call(plugin) { IContentRows.Stub.asInterface(it).cards(locale) },
                    )
                    if (cards.isEmpty()) return@mapNotNull null
                    Shelf(
                        title = plugin.descriptor.displayName,
                        tiles = cards.map { card ->
                            val image = if (card.hasImage) {
                                host.call(plugin) { IContentRows.Stub.asInterface(it).openImage(card.id) }
                                    ?.use { pfd ->
                                        BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                                            ?.asImageBitmap()
                                    }
                            } else {
                                null
                            }
                            HomeTile(
                                label = card.title,
                                image = image,
                                credit = card.credit.ifBlank { null },
                                tag = "cr_${plugin.descriptor.packageName}_${card.id}",
                                onClick = {
                                    lifecycleScope.launch {
                                        try {
                                            val intent = withContext(Dispatchers.IO) {
                                                host.call(plugin) {
                                                    IContentRows.Stub.asInterface(it).intentFor(card.id)
                                                }
                                            }
                                            if (intent != null) {
                                                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            }
                                        } catch (e: Exception) {
                                            android.util.Log.w("FireEscape", "content-row open failed", e)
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

    private fun reloadRecommendations() {
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { loadRecommendations() }
            proposals = loaded
            val top = loaded.firstOrNull()
            heroBackdrop = if (top != null && top.hasBackdrop) {
                withContext(Dispatchers.IO) { loadBackdrop(top) }
            } else {
                null
            }
        }
    }

    /** An external provider runs only while its publisher's signing key is trusted (M3.1). */
    private fun isProviderAllowed(plugin: org.fireescape.model.InstalledPlugin): Boolean =
        !plugin.descriptor.isExternal || trustedPublisherStore.isTrusted(
            TrustedPublisherStore.signingFingerprintsFor(
                packageManager,
                plugin.descriptor.packageName,
            ),
        )

    /**
     * Recommendation providers, asked at the data level the user granted and never
     * above it (M2.6). An external provider runs only while its publisher is trusted;
     * removing the publisher disables it from the next call on (M3.1). Every handover
     * is recorded in the data log. Proposals are ordered by confidence across
     * providers; the top one fills the hero slot.
     */
    private fun loadRecommendations(): List<Proposal> {
        val locale = resources.configuration.locales.get(0).toLanguageTag()
        return host.discover()
            .filter { it.descriptor.api == RecommendationContract.API && it.compatible }
            .filter(::isProviderAllowed)
            .flatMap { plugin ->
                if (!host.bind(plugin)) return@flatMap emptyList()
                val active = PermissionBroker.activeGrants(
                    plugin,
                    grantStore.grantsFor(plugin.descriptor.packageName),
                )
                val level = PermissionBroker.dataLevelFor(
                    plugin,
                    active,
                    isExternal = plugin.descriptor.isExternal,
                )
                runCatching {
                    // The log records every handover: provider, data level and time.
                    dataLogStore.record(
                        providerPackage = plugin.descriptor.packageName,
                        providerName = plugin.descriptor.displayName,
                        dataLevel = level,
                    )
                    RecommendationContract.validateProposals(
                        host.call(plugin) {
                            IRecommendation.Stub.asInterface(it).propose(
                                RecommendationRequest(level.name, locale, 10),
                            )
                        },
                    )
                }.getOrElse { e ->
                    android.util.Log.w("FireEscape", "recommendation provider failed", e)
                    emptyList()
                }
            }
            .sortedByDescending { it.confidence }
    }

    /** The backdrop bytes come from whichever allowed recommendation provider can serve them. */
    private fun loadBackdrop(proposal: Proposal): ImageBitmap? {
        for (plugin in host.discover()
            .filter { it.descriptor.api == RecommendationContract.API && it.compatible }
            .filter(::isProviderAllowed)) {
            if (!host.bind(plugin)) continue
            val image = runCatching {
                host.call(plugin) { IRecommendation.Stub.asInterface(it).openBackdrop(proposal.id) }
                    ?.use { pfd ->
                        BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)?.asImageBitmap()
                    }
            }.getOrNull()
            if (image != null) return image
        }
        return null
    }

    /** The recommendation row: every proposal shows its reason (M2.6). */
    private fun forYouShelf(): List<Shelf> =
        if (proposals.isEmpty()) {
            emptyList()
        } else {
            listOf(
                Shelf(
                    title = "For you",
                    tiles = proposals.mapIndexed { index, proposal ->
                        HomeTile(
                            label = proposal.title,
                            credit = proposal.reason,
                            tag = "rec_$index",
                        )
                    },
                ),
            )
        }

    private fun heroSlot(): HeroSlot? =
        proposals.firstOrNull()?.let { HeroSlot(it.title, it.tagline, heroBackdrop) }

    /**
     * Header widgets (M2.7): values are polled on a timer off the main thread, under
     * the contract timeout, so a dead or slow provider never blocks the home screen.
     * A provider that stops answering keeps its last value in [widgetValues]; a widget
     * that never answered is hidden.
     */
    private fun startWidgetPolling() {
        lifecycleScope.launch {
            while (isActive) {
                widgetChips = withContext(Dispatchers.IO) { pollWidgets() }
                delay(WidgetContract.POLL_MS)
            }
        }
    }

    private fun pollWidgets(): List<WidgetChip> {
        for (plugin in host.discover()
            .filter { it.descriptor.api == WidgetContract.API && it.compatible }) {
            val pkg = plugin.descriptor.packageName
            if (!host.bind(plugin)) continue
            runCatching {
                val widgets = WidgetContract.validateWidgets(
                    host.call(plugin) { IWidget.Stub.asInterface(it).widgets() },
                )
                for (info in widgets) {
                    val value = runCatching {
                        host.call(plugin) { IWidget.Stub.asInterface(it).value(info.id) }
                    }.getOrNull()
                    if (!value.isNullOrBlank()) {
                        widgetValues["$pkg/${info.id}"] = WidgetChip(info.label, value)
                    }
                }
            }.onFailure { android.util.Log.w("FireEscape", "widget provider failed", it) }
        }
        return widgetValues.values.toList()
    }

    /** Checks the idle timeout every few seconds; input resets it (M2.8). */
    private fun startIdleTimer() {
        lifecycleScope.launch {
            while (isActive) {
                delay(5_000)
                if (idle == null &&
                    IdlePolicy.shouldGoIdle(lastInputMs, SystemClock.uptimeMillis(), IdleContract.IDLE_TIMEOUT_MS)
                ) {
                    enterIdle()
                }
            }
        }
    }

    private fun enterIdle() {
        if (idle != null) return
        lifecycleScope.launch {
            val content = withContext(Dispatchers.IO) { loadIdleContent() }
            if (content != null) idle = content
        }
    }

    /** First item of the first answering idle provider; null leaves the home screen as is. */
    private fun loadIdleContent(): IdleContent? {
        val plugin = host.discover()
            .firstOrNull { it.descriptor.api == IdleContract.API && it.compatible }
            ?: return null
        if (!host.bind(plugin)) return null
        return runCatching {
            val items = IdleContract.validateItems(
                host.call(plugin) { IIdle.Stub.asInterface(it).items() },
            )
            val item = items.firstOrNull() ?: return null
            val pfd = host.call(plugin) { IIdle.Stub.asInterface(it).openMedia(item.id) }
                ?: return null
            if (item.kind == "still") {
                val bitmap = BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                pfd.close()
                bitmap?.asImageBitmap()?.let { IdleContent(image = it) }
            } else {
                val player = ExoPlayer.Builder(this@MainActivity)
                    .setMediaSourceFactory(
                        ProgressiveMediaSource.Factory(
                            DataSource.Factory {
                                FileDescriptorDataSource(pfd.fileDescriptor, 0, pfd.statSize)
                            },
                        ),
                    )
                    .build()
                player.repeatMode = Player.REPEAT_MODE_ONE
                player.playWhenReady = true
                player.setMediaItem(MediaItem.fromUri("fd://idle"))
                player.prepare()
                IdleContent(player = player)
            }
        }.getOrNull()
    }

    private fun exitIdle() {
        idle?.player?.release()
        idle = null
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
        unregisterReceiver(forceIdleReceiver)
        exitIdle()
        clearWallpaper("none")
        host.shutdown()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SELECT_THEME = "org.fireescape.launcher.SELECT_THEME"
        const val EXTRA_PACK = "pack"
        const val ACTION_SELECT_WALLPAPER = "org.fireescape.launcher.SELECT_WALLPAPER"
        const val EXTRA_MEDIA = "media"
        const val ACTION_FORCE_IDLE = "org.fireescape.launcher.FORCE_IDLE"

        /** The pack currently applied; readable by tests to prove live switching. */
        @Volatile
        var currentPackId: String = "dark-default"

        /** none | still | video | fallback; readable by tests. */
        @Volatile
        var wallpaperKind: String = "none"
    }
}
