package org.fireescape.plugin.contentrows;

import android.content.Intent;
import android.os.ParcelFileDescriptor;
import org.fireescape.plugin.contentrows.ContentCard;

/**
 * Content rows class contract, contentrows/1 (M2.3). The launcher lists cards(locale) on
 * the rows the plugin is bound to and starts intentFor(cardId) only when the user
 * selects a card. The launcher starts the intent itself: a background plugin process
 * may not start activities. Required credit text travels on the card and the launcher
 * displays it.
 */
interface IContentRows {
    /** The contract major this plugin implements. Must be 1 for contentrows/1. */
    int getPluginApiVersion();

    /**
     * The cards for the rows this plugin fills, in display order. Must answer fast:
     * the launcher calls it on the home screen under the contract timeout.
     */
    List<ContentCard> cards(String locale);

    /** The intent that opens one card, or null. Started only on explicit user selection. */
    Intent intentFor(String cardId);

    /**
     * The card's artwork bytes (image file), or null when the card has none. Called
     * off the main thread; a provider may fetch here, within the contract timeout.
     */
    ParcelFileDescriptor openImage(String cardId);
}
