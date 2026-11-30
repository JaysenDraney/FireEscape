package org.fireescape.plugin.widget;

import org.fireescape.plugin.widget.WidgetInfo;

/**
 * Widgets class contract, widget/1 (M2.7). Small live info in header slots: the
 * launcher lists what a plugin offers and polls value(widgetId) on a timer. Widgets
 * are display-only — they take no focus and open nothing. A widget whose provider
 * stops answering keeps its last value or hides; it never blocks the home screen.
 */
interface IWidget {
    /** The contract major this plugin implements. Must be 1 for widget/1. */
    int getPluginApiVersion();

    /** The widgets this plugin offers, in display order. */
    List<WidgetInfo> widgets();

    /** The widget's current value as plain text, or null when it has none yet. */
    String value(String widgetId);
}
