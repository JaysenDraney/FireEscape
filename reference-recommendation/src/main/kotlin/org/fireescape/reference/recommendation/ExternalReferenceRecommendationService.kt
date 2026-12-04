package org.fireescape.reference.recommendation

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.ParcelFileDescriptor
import org.fireescape.plugin.recommendation.IRecommendation
import org.fireescape.plugin.recommendation.Proposal
import org.fireescape.plugin.recommendation.RecommendationRequest

/**
 * Reference external recommendation plugin (M3.1): stands in for a provider that would
 * use a network service. It never reaches the network; it answers with one proposal
 * naming the data level it was answered at, so the L4 test can prove an external
 * provider runs only while its publisher is trusted and is handed nothing above the
 * external data level. Its confidence stays below the local picks' top proposal, so
 * it never displaces the hero when both providers are active.
 */
class ExternalReferenceRecommendationService : Service() {

    private val binder = object : IRecommendation.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun propose(request: RecommendationRequest?): List<Proposal> {
            val level = request?.dataLevel ?: "CANDIDATE_POOL"
            val proposal = Proposal(
                "ext-1",
                "External Pick",
                2025,
                "movie",
                "External pick at $level",
                0.5,
                "From a trusted external publisher",
                false,
            )
            return listOf(proposal).take((request?.limit ?: Int.MAX_VALUE).coerceAtLeast(0))
        }

        override fun openBackdrop(proposalId: String?): ParcelFileDescriptor? = null
    }

    override fun onBind(intent: Intent): IBinder = binder
}
