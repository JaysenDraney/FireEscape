package org.fireescape.reference.catalog

import android.app.Service
import android.content.Intent
import android.os.IBinder
import org.fireescape.plugin.catalog.CatalogTitle
import org.fireescape.plugin.catalog.ICatalog

/**
 * Reference catalog plugin (M2.4): a small offline sample catalog of public-domain
 * titles. Search and browse answer from this list only; the sample needs no network
 * and no API key. A provider that needs a key would use the user's own key, configured
 * in the provider itself — nothing secret crosses the catalog contract.
 */
class SampleCatalogService : Service() {

    private val credit = "Data: public-domain sample catalog"

    private val titles = listOf(
        CatalogTitle("moon-trip", "A Trip to the Moon", 1902, "movie", credit),
        CatalogTitle("caligari", "The Cabinet of Dr. Caligari", 1920, "movie", credit),
        CatalogTitle("nosferatu", "Nosferatu", 1922, "movie", credit),
        CatalogTitle("the-general", "The General", 1926, "movie", credit),
        CatalogTitle("haunted-hill", "House on Haunted Hill", 1959, "movie", credit),
        CatalogTitle("living-dead", "Night of the Living Dead", 1968, "movie", credit),
        CatalogTitle("pd-playhouse", "Public Domain Playhouse", 2024, "show", credit),
        CatalogTitle("silent-hour", "Silent Cinema Hour", 2023, "show", credit),
    )

    private val binder = object : ICatalog.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun search(query: String?, locale: String?): List<CatalogTitle> {
            val q = query?.trim()?.lowercase() ?: return emptyList()
            if (q.isEmpty()) return emptyList()
            return titles.filter { it.title.lowercase().contains(q) }
        }

        override fun categories(): List<String> = listOf("movie", "show")

        override fun browse(category: String?, locale: String?): List<CatalogTitle> =
            titles.filter { it.kind == category }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
