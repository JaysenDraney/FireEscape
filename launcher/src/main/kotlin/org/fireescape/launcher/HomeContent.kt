package org.fireescape.launcher

import androidx.compose.ui.graphics.ImageBitmap
import androidx.media3.common.Player

/** One tile on a shelf: an app, a plugin card, or a placeholder until plugin rows land. */
data class HomeTile(
    val label: String,
    val image: ImageBitmap? = null,
    /** Required credit text from a content source; the launcher displays it (M2.3). */
    val credit: String? = null,
    val onClick: (() -> Unit)? = null,
    /** Long-press Select opens the row editor (M2.2). */
    val onLongClick: (() -> Unit)? = null,
    /** Stable test tag; placeholders fall back to a positional tag. */
    val tag: String? = null,
)

/** One home-screen shelf. */
data class Shelf(val title: String, val tiles: List<HomeTile>) {
    /** Placeholder shelf for tests and previews: `count` labeled tiles. */
    constructor(title: String, tileCount: Int) : this(
        title,
        (0 until tileCount).map { HomeTile(label = "tile_$it") },
    )
}

/**
 * The hero slot (M2.6): the top recommendation, shown with its backdrop and tagline.
 * A proposal without a backdrop falls back to the theme surface, never to nothing.
 */
data class HeroSlot(
    val title: String,
    val tagline: String,
    val backdrop: ImageBitmap? = null,
)

/** One header widget chip (M2.7): small live info, display-only, never focusable. */
data class WidgetChip(val label: String, val value: String)

/**
 * Full-screen ambient content shown while the TV is idle (M2.8). The shelves stay
 * composed underneath, so leaving idle returns focus to where it was.
 */
data class IdleContent(val image: ImageBitmap? = null, val player: Player? = null)

/** What the home screen shows: shelves, or the empty state when no shelf has any tile. */
sealed interface HomeContent {
    data object Empty : HomeContent

    data class Shelves(val shelves: List<Shelf>) : HomeContent

    companion object {
        fun from(shelves: List<Shelf>): HomeContent =
            if (shelves.none { it.tiles.isNotEmpty() }) Empty else Shelves(shelves)
    }
}
