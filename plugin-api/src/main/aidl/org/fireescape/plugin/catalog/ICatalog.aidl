package org.fireescape.plugin.catalog;

import org.fireescape.plugin.catalog.CatalogTitle;

/**
 * Catalog providers class contract, catalog/1 (M2.4). The launcher sends a search query
 * or a browse request plus the locale, and nothing about what is installed or watched.
 * A provider that needs an API key uses the user's own key, configured in the provider
 * itself: no key ever crosses this interface. Results are metadata only; opening
 * something is the availability resolver's job (M2.5), never the catalog's.
 */
interface ICatalog {
    /** The contract major this plugin implements. Must be 1 for catalog/1. */
    int getPluginApiVersion();

    /** Titles matching the query, best match first. Empty query: empty list. */
    List<CatalogTitle> search(String query, String locale);

    /** The browse categories this provider offers, in display order. */
    List<String> categories();

    /** Titles in one category, as listed by categories(). Unknown category: empty list. */
    List<CatalogTitle> browse(String category, String locale);
}
