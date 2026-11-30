package org.fireescape.plugin.widget

import android.os.Parcel
import android.os.Parcelable

/** One widget a plugin offers for a header slot: an id and a display label. */
data class WidgetInfo(val id: String, val label: String) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(label)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<WidgetInfo> {
        override fun createFromParcel(parcel: Parcel): WidgetInfo = WidgetInfo(parcel)
        override fun newArray(size: Int): Array<WidgetInfo?> = arrayOfNulls(size)
    }
}

/** The published widgets contract, widget/1 (M2.7). */
object WidgetContract {
    const val API = "widget/1"
    const val ACTION = "org.fireescape.plugin.WIDGET"

    /** 2 s: a widget value must be cheap; slow sources cache on the provider side. */
    const val TIMEOUT_MS = 2_000L

    /** How often the launcher re-asks a widget for its value. */
    const val POLL_MS = 60_000L

    /** Widget list rules; throws IllegalArgumentException naming the broken rule. */
    fun validateWidgets(widgets: List<WidgetInfo>): List<WidgetInfo> {
        val seen = mutableSetOf<String>()
        for (widget in widgets) {
            require(widget.id.isNotBlank()) { "widget id is blank" }
            require(widget.label.isNotBlank()) { "widget label is blank for ${widget.id}" }
            require(seen.add(widget.id)) { "duplicate widget id ${widget.id}" }
        }
        return widgets
    }
}
