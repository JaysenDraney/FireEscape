package org.fireescape.launcher.search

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
    private lateinit var host: PluginHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        host = PluginHost(this)
        setContent {
            SearchScreen(query = query, results = results, onKey = ::handleKey)
        }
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

    override fun onDestroy() {
        host.shutdown()
        super.onDestroy()
    }
}
