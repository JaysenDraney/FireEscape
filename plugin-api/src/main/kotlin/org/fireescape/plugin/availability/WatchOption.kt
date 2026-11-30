package org.fireescape.plugin.availability

import android.content.Intent
import android.os.Parcel
import android.os.Parcelable

/**
 * One way to watch a title: where, on what terms, and the intent that opens it.
 * The intent is started by the launcher only when the user selects the option.
 */
data class WatchOption(
    val id: String,
    /** Display name of the service, e.g. "Spike Sample". */
    val service: String,
    /** "included", "rent", "buy" or "free". */
    val kind: String,
    /** Deep link at the title where a mapping exists; the app's home otherwise. */
    val intent: Intent,
) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readParcelable(Intent::class.java.classLoader, Intent::class.java)
            ?: Intent(),
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(service)
        dest.writeString(kind)
        dest.writeParcelable(intent, flags)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<WatchOption> {
        override fun createFromParcel(parcel: Parcel): WatchOption = WatchOption(parcel)
        override fun newArray(size: Int): Array<WatchOption?> = arrayOfNulls(size)
    }
}

/** The published availability resolvers contract, availability/1 (M2.5). */
object AvailabilityContract {
    const val API = "availability/1"
    const val ACTION = "org.fireescape.plugin.AVAILABILITY"

    /** 5 s: a resolver may consult its mappings or a remote source it caches. */
    const val TIMEOUT_MS = 5_000L

    val kinds = setOf("included", "rent", "buy", "free")

    // Both braces escaped: Android's Pattern rejects a lone '}' that the JVM accepts.
    private val placeholder = Regex("\\{([a-z]+)\\}")

    /** Option list rules; throws IllegalArgumentException naming the broken rule. */
    fun validateOptions(options: List<WatchOption>): List<WatchOption> {
        val seen = mutableSetOf<String>()
        for (option in options) {
            require(option.id.isNotBlank()) { "option id is blank" }
            require(option.service.isNotBlank()) { "option service is blank for ${option.id}" }
            require(option.kind in kinds) { "option kind must be included, rent, buy or free, got '${option.kind}'" }
            require(seen.add(option.id)) { "duplicate option id ${option.id}" }
        }
        return options
    }

    /**
     * Fills a deep-link template such as "myapp://title/{id}?q={name}" with URL-encoded
     * values. A placeholder without a value is an error naming the variable.
     */
    fun fillTemplate(template: String, vars: Map<String, String>): String =
        placeholder.replace(template) { match ->
            val name = match.groupValues[1]
            val value = vars[name]
                ?: throw IllegalArgumentException("template variable '$name' has no value")
            java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
        }
}
