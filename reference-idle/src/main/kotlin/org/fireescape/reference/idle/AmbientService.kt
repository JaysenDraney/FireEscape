package org.fireescape.reference.idle

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.IBinder
import android.os.ParcelFileDescriptor
import org.fireescape.plugin.idle.IIdle
import org.fireescape.plugin.idle.IdleItem
import java.io.File

/**
 * Reference idle plugin (M2.8): one generated ambient still. Bytes only — the
 * launcher decodes and shows it; the plugin opens nothing and takes no input.
 */
class AmbientService : Service() {

    private val binder = object : IIdle.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun items(): List<IdleItem> = listOf(IdleItem("ambient-still", "still"))

        override fun openMedia(itemId: String?): ParcelFileDescriptor? {
            if (itemId != "ambient-still") return null
            return ParcelFileDescriptor.open(stillFile(), ParcelFileDescriptor.MODE_READ_ONLY)
        }
    }

    /** 960x540 ambient still in the sample palette, generated once. */
    private fun stillFile(): File {
        val out = File(cacheDir, "ambient-still.png")
        if (!out.isFile) {
            val bitmap = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(0xFF0E2A2B.toInt())
            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        return out
    }

    override fun onBind(intent: Intent): IBinder = binder
}
