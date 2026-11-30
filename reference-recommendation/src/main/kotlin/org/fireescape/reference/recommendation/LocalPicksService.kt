package org.fireescape.reference.recommendation

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.IBinder
import android.os.ParcelFileDescriptor
import org.fireescape.plugin.recommendation.IRecommendation
import org.fireescape.plugin.recommendation.Proposal
import org.fireescape.plugin.recommendation.RecommendationRequest
import java.io.File

/**
 * Reference local recommendation plugin (M2.6): static picks that never leave the
 * device. Each proposal names the data level it was answered at, so the L4 test can
 * prove the launcher hands over nothing above the granted level. The backdrop is
 * generated on first use; the sample ships no binaries and needs no network.
 */
class LocalPicksService : Service() {

    private val binder = object : IRecommendation.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun propose(request: RecommendationRequest?): List<Proposal> {
            val level = request?.dataLevel ?: "CANDIDATE_POOL"
            val reason = "Local pick at $level"
            return listOf(
                Proposal("pick-moon", "A Trip to the Moon", 1902, "movie", reason, 0.9, "The first science-fiction film", true),
                Proposal("pick-caligari", "The Cabinet of Dr. Caligari", 1920, "movie", reason, 0.7, "", false),
                Proposal("pick-playhouse", "Public Domain Playhouse", 2024, "show", reason, 0.5, "Weekly public-domain theatre", false),
            ).take((request?.limit ?: Int.MAX_VALUE).coerceAtLeast(0))
        }

        override fun openBackdrop(proposalId: String?): ParcelFileDescriptor? {
            if (proposalId != "pick-moon") return null
            return ParcelFileDescriptor.open(backdropFile(), ParcelFileDescriptor.MODE_READ_ONLY)
        }
    }

    /** 640x360 backdrop in the sample palette, generated once. */
    private fun backdropFile(): File {
        val out = File(cacheDir, "backdrop-pick-moon.png")
        if (!out.isFile) {
            val bitmap = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(0xFF17444A.toInt())
            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        return out
    }

    override fun onBind(intent: Intent): IBinder = binder
}
