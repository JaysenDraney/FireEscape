package org.fireescape.reference.availability

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import org.fireescape.plugin.availability.AvailabilityContract
import org.fireescape.plugin.availability.IAvailability
import org.fireescape.plugin.availability.WatchOption

/**
 * Reference availability plugin (M2.5): sample deep-link mappings kept in the plugin.
 * A title with a mapping opens the target app at the title through a filled template;
 * any other title falls back to the app's home. The launcher starts the intent only
 * when the user selects the option, and never plays protected content itself.
 */
class SampleAvailabilityService : Service() {

    private val spikePackage = "org.fireescape.spike.plugin"

    private val binder = object : IAvailability.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun optionsFor(
            titleId: String?,
            titleName: String?,
            year: Int,
            kind: String?,
            region: String?,
        ): List<WatchOption> {
            if (titleId.isNullOrBlank()) return emptyList()
            return if (titleId == "moon-trip") {
                // A mapping exists: deep link at the title, filled from the template.
                listOf(
                    WatchOption(
                        id = "spike-deeplink",
                        service = "Spike Sample",
                        kind = "free",
                        intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(
                                AvailabilityContract.fillTemplate(
                                    "fireescape-spike://title/{id}",
                                    mapOf("id" to titleId),
                                ),
                            ),
                        ),
                    ),
                )
            } else {
                // No mapping: the app's home.
                listOf(
                    WatchOption(
                        id = "spike-home",
                        service = "Spike Sample",
                        kind = "free",
                        intent = Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                            .setPackage(spikePackage),
                    ),
                )
            }
        }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
