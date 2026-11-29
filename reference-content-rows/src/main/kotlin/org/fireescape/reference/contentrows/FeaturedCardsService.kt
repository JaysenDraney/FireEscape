package org.fireescape.reference.contentrows

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.provider.Settings
import org.fireescape.plugin.contentrows.ContentCard
import org.fireescape.plugin.contentrows.IContentRows
import java.io.File

/**
 * Reference content-rows plugin (M2.3): a small offline sample feed. Cards carry the
 * credit text their source requires; the launcher displays it. The launcher asks
 * intentFor(cardId) and starts it only when the user selects a card — the plugin opens
 * nothing itself. Artwork is generated on first use, so the sample ships no binaries.
 */
class FeaturedCardsService : Service() {

    private val cards = listOf(
        ContentCard(
            id = "device",
            title = "About this TV",
            subtitle = "System information",
            credit = "",
            hasImage = false,
        ),
        ContentCard(
            id = "docs",
            title = "FireEscape docs",
            subtitle = "Read the documentation",
            credit = "Sample feed — credit: FireEscape project",
            hasImage = true,
        ),
        ContentCard(
            id = "roadmap",
            title = "Roadmap",
            subtitle = "What ships next",
            credit = "Sample feed — credit: FireEscape project",
            hasImage = true,
        ),
    )

    private val binder = object : IContentRows.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun cards(locale: String?): List<ContentCard> = cards

        override fun intentFor(cardId: String?): Intent? {
            // Standard actions first, TV settings components as fallback: images differ.
            val candidates = when (cardId) {
                "device" -> listOf(
                    Intent(Settings.ACTION_DEVICE_INFO_SETTINGS),
                    tvSettings(".about.AboutActivity"),
                )
                "docs" -> listOf(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JaysenDraney/FireEscape")),
                )
                "roadmap" -> listOf(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/JaysenDraney/FireEscape/blob/main/website/src/content/docs/project/roadmap.md"),
                    ),
                )
                else -> return null
            }
            return candidates.firstOrNull { packageManager.resolveActivity(it, 0) != null }
        }

        override fun openImage(cardId: String?): ParcelFileDescriptor? {
            if (cardId == null || cards.none { it.id == cardId && it.hasImage }) return null
            return ParcelFileDescriptor.open(imageFile(cardId), ParcelFileDescriptor.MODE_READ_ONLY)
        }
    }

    private fun tvSettings(activity: String): Intent =
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings$activity")

    /** 400x225 card artwork in the sample palette, generated once per card. */
    private fun imageFile(id: String): File {
        val out = File(cacheDir, "card-$id.png")
        if (!out.isFile) {
            val bitmap = Bitmap.createBitmap(400, 225, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(if (id == "docs") 0xFF17444A.toInt() else 0xFF0E2A2B.toInt())
            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        return out
    }

    override fun onBind(intent: Intent): IBinder = binder
}
