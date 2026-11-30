package org.fireescape.plugin.availability;

import android.content.Intent;
import org.fireescape.plugin.availability.WatchOption;

/**
 * Availability resolvers class contract, availability/1 (M2.5). The launcher sends a
 * title and the region; the plugin returns the ways to watch it. Each option carries
 * the intent that opens it: a deep link at the title where a mapping exists, the
 * app's home otherwise. The launcher starts the intent only when the user selects the
 * option; the launcher never plays protected content itself.
 */
interface IAvailability {
    /** The contract major this plugin implements. Must be 1 for availability/1. */
    int getPluginApiVersion();

    /**
     * The ways to watch one title, best first. Unknown title: empty list. The resolver
     * must not need to know what is installed: the launcher resolves the intents.
     */
    List<WatchOption> optionsFor(String titleId, String titleName, int year, String kind, String region);
}
