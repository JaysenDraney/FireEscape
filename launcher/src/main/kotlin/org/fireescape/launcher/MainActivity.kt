package org.fireescape.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fireescape.launcher.apps.AppEntry
import org.fireescape.launcher.apps.InstalledApps

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<AppEntry>>(emptyList())

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Installs and removals refresh the row without a restart.
            apps = InstalledApps.load(packageManager, packageName)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Home is the root of the task: Back never leaves the launcher.
        onBackPressedDispatcher.addCallback(this) {}
        apps = InstalledApps.load(packageManager, packageName)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
        setContent {
            HomeScreen(
                shelves = listOf(
                    Shelf(
                        title = "Apps",
                        tiles = apps.map { entry ->
                            HomeTile(
                                label = entry.label,
                                image = entry.banner ?: entry.icon,
                                onClick = { launch(entry) },
                                tag = "app_${entry.packageName}",
                            )
                        },
                    ),
                ),
            )
        }
    }

    private fun launch(entry: AppEntry) {
        startActivity(
            Intent().setComponent(entry.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun onDestroy() {
        unregisterReceiver(packageReceiver)
        super.onDestroy()
    }
}
