package org.fireescape.launcher.apps

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** The pure part of the app list: what L1 tests. */
data class AppInfo(val packageName: String, val label: String)

object AppList {
    /** Drops the launcher itself, dedupes by package, sorts by label ignoring case. */
    fun normalize(entries: List<AppInfo>, selfPackage: String): List<AppInfo> =
        entries.filter { it.packageName != selfPackage }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
}

/** One launchable TV app as the home row shows it. */
data class AppEntry(
    val packageName: String,
    val label: String,
    val component: ComponentName,
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
)

object InstalledApps {
    /** Every app with a TV (leanback) launcher entry, except the launcher itself. */
    fun load(pm: PackageManager, selfPackage: String): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        val infos = AppList.normalize(
            resolved.map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) },
            selfPackage,
        )
        return infos.mapNotNull { info ->
            val ri = resolved.firstOrNull { it.activityInfo.packageName == info.packageName }
                ?: return@mapNotNull null
            AppEntry(
                packageName = info.packageName,
                label = info.label,
                component = ComponentName(ri.activityInfo.packageName, ri.activityInfo.name),
                banner = ri.activityInfo.loadBanner(pm)?.toImageBitmap(),
                icon = ri.activityInfo.loadIcon(pm)?.toImageBitmap(),
            )
        }
    }
}

fun Drawable.toImageBitmap(): ImageBitmap {
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
