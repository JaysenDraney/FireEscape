package org.fireescape.reference.launchsource

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.provider.Settings
import org.fireescape.plugin.launchsource.ILaunchSource
import org.fireescape.plugin.launchsource.LaunchItem

/**
 * Reference launch-source plugin (M1.2): settings shortcuts. Items are listed by the
 * launcher; the launcher starts intentFor(itemId) only when the user selects an item.
 */
class SettingsShortcutsService : Service() {

    private val items = listOf(
        LaunchItem("display", "Display & sound"),
        LaunchItem("about", "About this TV"),
        LaunchItem("home", "All settings"),
    )

    private val binder = object : ILaunchSource.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun items(): List<LaunchItem> = items

        override fun intentFor(itemId: String): Intent? {
            // Standard actions first, TV settings components as fallback: images differ.
            val candidates = when (itemId) {
                "display" -> listOf(
                    Intent(Settings.ACTION_DISPLAY_SETTINGS),
                    tvSettings(".device.displaysound.DisplaySoundActivity"),
                )
                "about" -> listOf(
                    Intent(Settings.ACTION_DEVICE_INFO_SETTINGS),
                    tvSettings(".about.AboutActivity"),
                )
                "home" -> listOf(
                    Intent(Settings.ACTION_SETTINGS),
                    tvSettings(".MainSettings"),
                )
                else -> return null
            }
            return candidates.firstOrNull {
                packageManager.resolveActivity(it, 0) != null
            }
        }
    }

    private fun tvSettings(activity: String): Intent =
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings$activity")

    override fun onBind(intent: Intent): IBinder = binder
}
