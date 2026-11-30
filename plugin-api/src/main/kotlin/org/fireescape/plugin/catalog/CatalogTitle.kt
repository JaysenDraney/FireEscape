package org.fireescape.plugin.catalog

import android.os.Parcel
import android.os.Parcelable

/** One title in a catalog: stable id, display metadata, and required credit text. */
data class CatalogTitle(
    val id: String,
    val title: String,
    /** Release year, or 0 when unknown. */
    val year: Int,
    /** "movie" or "show". */
    val kind: String,
    /** Required credit or license text; the launcher displays it when non-blank. */
    val credit: String,
) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt(),
        parcel.readString() ?: "",
        parcel.readString() ?: "",
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(title)
        dest.writeInt(year)
        dest.writeString(kind)
        dest.writeString(credit)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<CatalogTitle> {
        override fun createFromParcel(parcel: Parcel): CatalogTitle = CatalogTitle(parcel)
        override fun newArray(size: Int): Array<CatalogTitle?> = arrayOfNulls(size)
    }
}

/** The published catalog providers contract, catalog/1 (M2.4). */
object CatalogContract {
    const val API = "catalog/1"
    const val ACTION = "org.fireescape.plugin.CATALOG"

    /** 5 s: a provider may query its source within its own caching limits. */
    const val TIMEOUT_MS = 5_000L

    val kinds = setOf("movie", "show")

    /** Title list rules; throws IllegalArgumentException naming the broken rule. */
    fun validateTitles(titles: List<CatalogTitle>): List<CatalogTitle> {
        val seen = mutableSetOf<String>()
        for (title in titles) {
            require(title.id.isNotBlank()) { "title id is blank" }
            require(title.title.isNotBlank()) { "title name is blank for ${title.id}" }
            require(title.kind in kinds) { "title kind must be movie or show, got '${title.kind}'" }
            require(title.year >= 0) { "title year must not be negative for ${title.id}" }
            require(seen.add(title.id)) { "duplicate title id ${title.id}" }
        }
        return titles
    }

    /**
     * Merges one result list per provider (in provider order) into a single list:
     * duplicates by normalized name, year and kind are dropped, keeping the first
     * provider's entry. Provider order is the order the launcher discovered them.
     */
    fun mergeResults(perProvider: List<List<CatalogTitle>>): List<CatalogTitle> {
        val seen = mutableSetOf<String>()
        val merged = mutableListOf<CatalogTitle>()
        for (titles in perProvider) {
            for (title in titles) {
                val key = "${title.title.lowercase().trim()}|${title.year}|${title.kind}"
                if (seen.add(key)) merged.add(title)
            }
        }
        return merged
    }
}
