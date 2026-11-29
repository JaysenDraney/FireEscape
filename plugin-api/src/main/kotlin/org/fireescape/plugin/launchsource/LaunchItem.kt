package org.fireescape.plugin.launchsource

import android.os.Parcel
import android.os.Parcelable

/** One launchable item offered by a launch-source plugin. */
data class LaunchItem(val id: String, val label: String) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(label)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<LaunchItem> {
        override fun createFromParcel(parcel: Parcel): LaunchItem = LaunchItem(parcel)
        override fun newArray(size: Int): Array<LaunchItem?> = arrayOfNulls(size)
    }
}
