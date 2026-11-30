package org.fireescape.plugin.idle

import android.os.Parcel
import android.os.Parcelable

/** One ambient item: an id and whether its bytes are a still image or a video. */
data class IdleItem(val id: String, val kind: String) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(kind)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<IdleItem> {
        override fun createFromParcel(parcel: Parcel): IdleItem = IdleItem(parcel)
        override fun newArray(size: Int): Array<IdleItem?> = arrayOfNulls(size)
    }
}

/** The published idle providers contract, idle/1 (M2.8). */
object IdleContract {
    const val API = "idle/1"
    const val ACTION = "org.fireescape.plugin.IDLE"

    /** 5 s: an ambient still may be generated on first use. */
    const val TIMEOUT_MS = 5_000L

    /** The home screen goes idle after this long without any remote input. */
    const val IDLE_TIMEOUT_MS = 5 * 60_000L

    val kinds = setOf("still", "video")

    /** Item list rules; throws IllegalArgumentException naming the broken rule. */
    fun validateItems(items: List<IdleItem>): List<IdleItem> {
        val seen = mutableSetOf<String>()
        for (item in items) {
            require(item.id.isNotBlank()) { "idle item id is blank" }
            require(item.kind in kinds) { "idle item kind must be still or video, got '${item.kind}'" }
            require(seen.add(item.id)) { "duplicate idle item id ${item.id}" }
        }
        return items
    }
}
