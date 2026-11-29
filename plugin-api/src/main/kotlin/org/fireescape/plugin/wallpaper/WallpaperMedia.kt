package org.fireescape.plugin.wallpaper

import android.os.Parcel
import android.os.Parcelable

/** One wallpaper media item: a still image or a video, with credit. */
data class WallpaperMedia(
    val id: String,
    val kind: String,
    val title: String,
    val credit: String,
    val durationSeconds: Int,
) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt(),
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(kind)
        dest.writeString(title)
        dest.writeString(credit)
        dest.writeInt(durationSeconds)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<WallpaperMedia> {
        override fun createFromParcel(parcel: Parcel): WallpaperMedia = WallpaperMedia(parcel)
        override fun newArray(size: Int): Array<WallpaperMedia?> = arrayOfNulls(size)
    }
}

/** The published wallpaper contract, wallpaper/1 (M1.4). */
object WallpaperContract {
    const val API = "wallpaper/1"
    const val ACTION = "org.fireescape.plugin.WALLPAPER"
    /** 5 s: a provider may encode or fetch media on first use. */
    const val TIMEOUT_MS = 5_000L

    val kinds = setOf("still", "video")

    /** Media list rules; throws IllegalArgumentException naming the broken rule. */
    fun validateMedia(items: List<WallpaperMedia>): List<WallpaperMedia> {
        val seen = mutableSetOf<String>()
        for (item in items) {
            require(item.id.isNotBlank()) { "media id is blank" }
            require(seen.add(item.id)) { "duplicate media id ${item.id}" }
            require(item.kind in kinds) { "media kind must be still or video, got '${item.kind}'" }
            require(item.title.isNotBlank()) { "media title is blank for ${item.id}" }
            if (item.kind == "video") {
                require(item.durationSeconds > 0) { "video duration must be positive for ${item.id}" }
            }
        }
        return items
    }
}
