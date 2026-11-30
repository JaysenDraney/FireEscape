package org.fireescape.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/**
 * Home screen shell. Shelves scroll, and Compose brings a newly focused tile into view,
 * so D-pad focus never leaves the screen. Colors and background come from the active
 * Tier 0 theme pack; switching packs recomposes without a restart.
 */
@Composable
fun HomeScreen(
    shelves: List<Shelf>,
    theme: HomeTheme = HomeTheme.Default,
    wallpaperImage: ImageBitmap? = null,
    wallpaperPlayer: Player? = null,
    hero: HeroSlot? = null,
    widgets: List<WidgetChip> = emptyList(),
    idle: IdleContent? = null,
    onIdleExit: () -> Unit = {},
    onNearEnd: (() -> Unit)? = null,
) {
    when (val content = HomeContent.from(shelves)) {
        HomeContent.Empty -> EmptyHome(theme, wallpaperImage, wallpaperPlayer, widgets, idle, onIdleExit)
        is HomeContent.Shelves ->
            ShelvesHome(
                content.shelves, theme, wallpaperImage, wallpaperPlayer,
                hero, widgets, idle, onIdleExit, onNearEnd,
            )
    }
}

/**
 * The idle overlay (M2.8): full-screen ambient content above everything. It takes
 * no focus; the shelves stay composed underneath, so any remote button that leaves
 * idle returns focus to where it was. The root preview key consumes the button that
 * leaves idle, so it never also activates a tile.
 */
@Composable
private fun IdleOverlay(idle: IdleContent) {
    Box(
        modifier = Modifier
            .testTag("idle_overlay")
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black),
    ) {
        if (idle.image != null) {
            Image(
                bitmap = idle.image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        if (idle.player != null) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false
                        player = idle.player
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Header widgets (M2.7): small live info chips above the rows. Display-only — they
 * carry no focus modifier, so the D-pad can never land on them and they can never
 * take focus away from the rows.
 */
@Composable
private fun WidgetHeader(widgets: List<WidgetChip>, theme: HomeTheme) {
    if (widgets.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        widgets.forEachIndexed { index, chip ->
            Box(
                modifier = Modifier
                    .testTag("widget_$index")
                    .background(theme.surface, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    "${chip.label}: ${chip.value}",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.text,
                )
            }
        }
    }
}

/** The wallpaper layer: a provider's still or video, above the theme background. */
@Composable
private fun WallpaperLayer(wallpaperImage: ImageBitmap?, wallpaperPlayer: Player?) {
    if (wallpaperImage != null) {
        Image(
            bitmap = wallpaperImage,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
    if (wallpaperPlayer != null) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    useController = false
                    player = wallpaperPlayer
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun EmptyHome(
    theme: HomeTheme,
    wallpaperImage: ImageBitmap?,
    wallpaperPlayer: Player?,
    widgets: List<WidgetChip>,
    idle: IdleContent?,
    onIdleExit: () -> Unit,
) {
    var idleExitArmed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .testTag("empty_state")
            .fillMaxSize()
            .background(theme.background)
            .onPreviewKeyEvent { event ->
                when {
                    idle != null -> {
                        if (event.type == KeyEventType.KeyDown) {
                            idleExitArmed = true
                            onIdleExit()
                        }
                        true
                    }
                    idleExitArmed -> {
                        if (event.type == KeyEventType.KeyUp) idleExitArmed = false
                        true
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (theme.backgroundImage != null) {
            Image(
                bitmap = theme.backgroundImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        WallpaperLayer(wallpaperImage, wallpaperPlayer)
        Box(modifier = Modifier.align(Alignment.TopStart).padding(48.dp)) {
            WidgetHeader(widgets, theme)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("FireEscape", style = MaterialTheme.typography.displaySmall, color = theme.text)
            Text("No plugins yet", style = MaterialTheme.typography.titleLarge, color = theme.text)
            Text(
                "Install a plugin to fill your home screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.muted,
            )
        }
        if (idle != null) IdleOverlay(idle)
    }
}

@Composable
private fun ShelvesHome(
    shelves: List<Shelf>,
    theme: HomeTheme,
    wallpaperImage: ImageBitmap?,
    wallpaperPlayer: Player?,
    hero: HeroSlot?,
    widgets: List<WidgetChip>,
    idle: IdleContent?,
    onIdleExit: () -> Unit,
    onNearEnd: (() -> Unit)?,
) {
    var lastFocused by rememberSaveable { mutableStateOf("tile_0_0") }
    // The press that leaves idle is consumed whole (down and up), so the same button
    // never also activates the tile underneath.
    var idleExitArmed by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    // Rows far below the screen are asked only when the user scrolls near them.
    LaunchedEffect(scrollState.value, scrollState.maxValue) {
        if (onNearEnd != null && scrollState.value >= scrollState.maxValue - 600) {
            onNearEnd()
        }
    }
    val requesters = remember { mutableMapOf<String, FocusRequester>() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                requesters[lastFocused]?.requestFocus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .onPreviewKeyEvent { event ->
                when {
                    idle != null -> {
                        if (event.type == KeyEventType.KeyDown) {
                            idleExitArmed = true
                            onIdleExit()
                        }
                        true
                    }
                    idleExitArmed -> {
                        if (event.type == KeyEventType.KeyUp) idleExitArmed = false
                        true
                    }
                    else -> false
                }
            },
    ) {
        if (theme.backgroundImage != null) {
            Image(
                bitmap = theme.backgroundImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        WallpaperLayer(wallpaperImage, wallpaperPlayer)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(48.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("FireEscape", style = MaterialTheme.typography.displaySmall, color = theme.text)
                WidgetHeader(widgets, theme)
            }
            if (hero != null) Hero(hero, theme)
            shelves.forEachIndexed { rowIndex, shelf ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(shelf.title, style = MaterialTheme.typography.titleMedium, color = theme.text)
                    if (shelf.tiles.isEmpty()) {
                        Text(
                            "Nothing here yet",
                            modifier = Modifier.testTag("shelf_empty_$rowIndex"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.muted,
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            shelf.tiles.forEachIndexed { column, tile ->
                                val tag = tile.tag ?: "tile_${rowIndex}_$column"
                                Tile(
                                    tag = tag,
                                    tile = tile,
                                    theme = theme,
                                    requester = requesters.getOrPut(tag) { FocusRequester() },
                                    onFocus = { lastFocused = it },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (idle != null) IdleOverlay(idle)
    }
}

/**
 * The hero slot (M2.6): the top recommendation with its backdrop and tagline.
 * Display-only — it takes no focus, so the D-pad flow through the rows is unchanged.
 * Without a backdrop the title and tagline sit on the theme surface.
 */
@Composable
private fun Hero(hero: HeroSlot, theme: HomeTheme) {
    Box(
        modifier = Modifier
            .testTag("hero")
            .fillMaxWidth()
            .height(240.dp)
            .background(theme.surface, RoundedCornerShape(8.dp)),
    ) {
        if (hero.backdrop != null) {
            Image(
                bitmap = hero.backdrop,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(androidx.compose.ui.graphics.Color(0xB3000000))
                .padding(16.dp),
        ) {
            Text(
                hero.title,
                style = MaterialTheme.typography.displaySmall,
                color = androidx.compose.ui.graphics.Color.White,
            )
            if (hero.tagline.isNotBlank()) {
                Text(
                    hero.tagline,
                    style = MaterialTheme.typography.titleMedium,
                    color = androidx.compose.ui.graphics.Color(0xFFDDDDDD),
                )
            }
        }
    }
}

@Composable
fun Tile(
    tag: String,
    tile: HomeTile,
    theme: HomeTheme = HomeTheme.Default,
    requester: FocusRequester = remember { FocusRequester() },
    onFocus: (String) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    var longPressFired by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .testTag(tag)
            .width(200.dp)
            .height(112.dp)
            .background(theme.surface, RoundedCornerShape(8.dp))
            .border(
                width = if (focused) 4.dp else 0.dp,
                color = if (focused) theme.accent else androidx.compose.ui.graphics.Color.Transparent,
                shape = RoundedCornerShape(8.dp),
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus(tag)
            }
            .focusRequester(requester)
            .semantics { onClick { tile.onClick?.invoke(); true } }
            // D-pad Select activates the tile; holding Select (key repeats) opens the
            // row editor, like a TV remote's OK button.
            .onPreviewKeyEvent { event ->
                val isSelect = event.key == Key.Enter || event.key == Key.NumPadEnter ||
                    event.key == Key.DirectionCenter
                when {
                    !isSelect -> false
                    event.type == KeyEventType.KeyDown &&
                        (event.nativeKeyEvent.repeatCount >= 1 || event.nativeKeyEvent.isLongPress) -> {
                        if (!longPressFired) {
                            longPressFired = true
                            tile.onLongClick?.invoke()
                        }
                        true
                    }
                    event.type == KeyEventType.KeyDown -> true
                    else -> {
                        if (!longPressFired) tile.onClick?.invoke()
                        longPressFired = false
                        true
                    }
                }
            }
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        if (tile.image != null) {
            Image(
                bitmap = tile.image,
                contentDescription = tile.label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        if (tile.credit != null) {
            // Required credit text travels with the card and is always displayed (M2.3).
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        if (tile.image != null) androidx.compose.ui.graphics.Color(0xB3000000)
                        else androidx.compose.ui.graphics.Color.Transparent,
                    )
                    .padding(8.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                if (tile.image != null) {
                    Text(
                        tile.label,
                        color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        tile.label,
                        color = theme.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    tile.credit,
                    modifier = Modifier.testTag("${tag}_credit"),
                    color = if (tile.image != null) androidx.compose.ui.graphics.Color(0xFFDDDDDD)
                    else theme.muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (tile.image == null) {
            Text(
                tile.label,
                color = theme.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}
