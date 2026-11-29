package org.fireescape.plugin.contentrows

import android.os.Parcel
import android.os.Parcelable

/**
 * One card in a content row: what the launcher shows, plus the credit text its source
 * requires. The target is never part of the card; the launcher asks intentFor(cardId)
 * only when the user selects it.
 */
data class ContentCard(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Required credit or license text; the launcher displays it when non-blank. */
    val credit: String,
    /** True when openImage(id) yields artwork for this card. */
    val hasImage: Boolean,
) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readByte() != 0.toByte(),
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(title)
        dest.writeString(subtitle)
        dest.writeString(credit)
        dest.writeByte(if (hasImage) 1 else 0)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<ContentCard> {
        override fun createFromParcel(parcel: Parcel): ContentCard = ContentCard(parcel)
        override fun newArray(size: Int): Array<ContentCard?> = arrayOfNulls(size)
    }
}

/** The published content rows contract, contentrows/1 (M2.3). */
object ContentRowsContract {
    const val API = "contentrows/1"
    const val ACTION = "org.fireescape.plugin.CONTENT_ROWS"

    /** 5 s: cards() must be fast, but openImage() may fetch artwork. */
    const val TIMEOUT_MS = 5_000L

    /**
     * Card list rules: non-blank ids and titles, unique ids. Throws
     * IllegalArgumentException naming the broken rule; the launcher then skips the row.
     */
    fun validateCards(cards: List<ContentCard>): List<ContentCard> {
        val seen = mutableSetOf<String>()
        for (card in cards) {
            require(card.id.isNotBlank()) { "card id is blank" }
            require(card.title.isNotBlank()) { "card title is blank for ${card.id}" }
            require(seen.add(card.id)) { "duplicate card id ${card.id}" }
        }
        return cards
    }
}
