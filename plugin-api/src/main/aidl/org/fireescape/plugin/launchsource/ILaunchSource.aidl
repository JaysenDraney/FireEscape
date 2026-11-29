package org.fireescape.plugin.launchsource;

import android.content.Intent;
import org.fireescape.plugin.launchsource.LaunchItem;

/**
 * Launch sources class contract, launchsource/1 (M1.2). The launcher lists items() on a
 * shelf and starts intentFor(itemId) only when the user selects an item. The launcher
 * starts the intent itself: a background plugin process may not start activities.
 */
interface ILaunchSource {
    /** The contract major this plugin implements. Must be 1 for launchsource/1. */
    int getPluginApiVersion();

    /** The items this source offers. Never opened by the launcher on its own. */
    List<LaunchItem> items();

    /** The intent that opens one item, or null. Started only on explicit user selection. */
    Intent intentFor(String itemId);
}
