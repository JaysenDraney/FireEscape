package org.fireescape.launcher.search

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fireescape.launcher.plugin.PluginHost
import org.fireescape.plugin.availability.AvailabilityContract
import org.fireescape.plugin.availability.IAvailability
import org.fireescape.plugin.availability.WatchOption
import org.fireescape.plugin.catalog.CatalogContract
import org.fireescape.plugin.catalog.CatalogTitle
import org.fireescape.plugin.catalog.ICatalog

/**
 * Search across every enabled catalog provider (M2.4). Each query goes to every
 * provider; the launcher merges the results and drops duplicates. Providers that need
 * an API key use the user's own key inside the provider — nothing secret crosses here.
 */
class SearchActivity : ComponentActivity() {
    private var query by mutableStateOf("")
    private var results by mutableStateOf<List<CatalogTitle>>(emptyList())
    private var selected by mutableStateOf<CatalogTitle?>(null)
    private var options by mutableStateOf<List<WatchOption>>(emptyList())
    private lateinit var host: PluginHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        host = PluginHost(this)
        setContent {
            SearchScreen(
                query = query,
                results = results,
                onKey = ::handleKey,
                selected = selected,
                options = options,
                onSelect = ::handleSelect,
                onWatch = ::handleWatch,
            )
        }
    }

    /** Selecting a result asks every availability resolver how to watch it (M2.5). */
    private fun handleSelect(title: CatalogTitle) {
        selected = title
        options = emptyList()
        lifecycleScope.launch {
            options = withContext(Dispatchers.IO) { queryAvailability(title) }
        }
    }

    /** The launcher starts the option's intent itself, on explicit selection only. */
    private fun handleWatch(option: WatchOption) {
        runCatching { startActivity(option.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { android.util.Log.w("FireEscape", "watch option open failed", it) }
    }

    private fun handleKey(key: String) {
        query = when (key) {
            "space" -> "$query "
            "delete" -> query.dropLast(1)
            "clear" -> ""
            else -> "$query$key"
        }
        refresh()
    }

    private fun refresh() {
        val q = query
        lifecycleScope.launch {
            results = withContext(Dispatchers.IO) { searchAll(q) }
        }
    }

    /** One validated list per answering provider, merged in discovery order. */
    private fun searchAll(q: String): List<CatalogTitle> {
        if (q.isBlank()) return emptyList()
        val locale = resources.configuration.locales.get(0).toLanguageTag()
        val perProvider = host.discover()
            .filter { it.descriptor.api == CatalogContract.API && it.compatible }
            .mapNotNull { plugin ->
                if (!host.bind(plugin)) return@mapNotNull null
                runCatching {
                    CatalogContract.validateTitles(
                        host.call(plugin) { ICatalog.Stub.asInterface(it).search(q, locale) },
                    )
                }.getOrNull()
            }
        return CatalogContract.mergeResults(perProvider)
    }

    /** Watch options from every answering resolver, in discovery order. */
    private fun queryAvailability(title: CatalogTitle): List<WatchOption> {
        val region = resources.configuration.locales.get(0).country
        return host.discover()
            .filter { it.descriptor.api == AvailabilityContract.API && it.compatible }
            .mapNotNull { plugin ->
                if (!host.bind(plugin)) return@mapNotNull null
                runCatching {
                    AvailabilityContract.validateOptions(
                        host.call(plugin) {
                            IAvailability.Stub.asInterface(it).optionsFor(
                                title.id, title.title, title.year, title.kind, region,
                            )
                        },
                    )
                }.getOrNull()
            }
            .flatten()
    }

    override fun onDestroy() {
        host.shutdown()
        super.onDestroy()
    }
}
