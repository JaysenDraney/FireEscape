package org.fireescape.plugin.wallpaper;

import android.os.ParcelFileDescriptor;
import org.fireescape.plugin.wallpaper.WallpaperMedia;

/**
 * Wallpaper providers class contract, wallpaper/1 (M1.4). The launcher lists media()
 * and opens one item's bytes with openMedia(id); the bytes never execute, they only
 * decode as an image or play as video behind the home screen.
 */
interface IWallpaper {
    /** The contract major this plugin implements. Must be 1 for wallpaper/1. */
    int getPluginApiVersion();

    /** Ordered media items: still images or video, with title and credit. */
    List<WallpaperMedia> media();

    /** The bytes of one media item, or null. Image or video only; never code. */
    ParcelFileDescriptor openMedia(String id);
}
