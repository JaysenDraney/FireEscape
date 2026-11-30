package org.fireescape.plugin.idle;

import android.os.ParcelFileDescriptor;
import org.fireescape.plugin.idle.IdleItem;

/**
 * Idle providers class contract, idle/1 (M2.8). Full-screen ambient content while the
 * TV is idle. Same shape as wallpaper/1: bytes only, decoded or played by the
 * launcher. Any remote button leaves idle; the launcher returns focus to where it was.
 */
interface IIdle {
    /** The contract major this plugin implements. Must be 1 for idle/1. */
    int getPluginApiVersion();

    /** The ambient items this provider offers, in the order the launcher should play them. */
    List<IdleItem> items();

    /** The item's bytes (image or video file), or null when it has none. */
    ParcelFileDescriptor openMedia(String itemId);
}
