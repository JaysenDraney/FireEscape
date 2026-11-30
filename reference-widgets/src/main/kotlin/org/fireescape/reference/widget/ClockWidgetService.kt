package org.fireescape.reference.widget

import android.app.Service
import android.content.Intent
import android.os.IBinder
import org.fireescape.plugin.widget.IWidget
import org.fireescape.plugin.widget.WidgetInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reference widgets plugin (M2.7): a live clock and a static sample "weather" value.
 * Values are plain text the launcher polls; the widget takes no focus and opens
 * nothing. Needs no network and no key.
 */
class ClockWidgetService : Service() {

    private val binder = object : IWidget.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun widgets(): List<WidgetInfo> = listOf(
            WidgetInfo("clock", "Clock"),
            WidgetInfo("weather", "Weather"),
        )

        override fun value(widgetId: String?): String? = when (widgetId) {
            "clock" -> SimpleDateFormat("HH:mm", Locale.US).format(Date())
            "weather" -> "18 C, clear (sample)"
            else -> null
        }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
