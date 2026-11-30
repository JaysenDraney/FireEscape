package org.fireescape.plugin.recommendation

import android.os.Parcel
import android.os.Parcelable

/**
 * What the launcher hands a recommendation provider: the data level the user granted
 * (never more), the locale, and how many proposals the home screen can show.
 */
data class RecommendationRequest(
    /** One of the DataLevel names: CANDIDATE_POOL, PLUS_RATINGS, PLUS_WATCH_HISTORY. */
    val dataLevel: String,
    val locale: String,
    val limit: Int,
) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt(),
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(dataLevel)
        dest.writeString(locale)
        dest.writeInt(limit)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<RecommendationRequest> {
        override fun createFromParcel(parcel: Parcel): RecommendationRequest =
            RecommendationRequest(parcel)

        override fun newArray(size: Int): Array<RecommendationRequest?> = arrayOfNulls(size)
    }
}

/**
 * One ranked proposal. The reason is required and the launcher displays it: a
 * proposal the user cannot understand is a proposal the user cannot trust.
 */
data class Proposal(
    val id: String,
    val title: String,
    val year: Int,
    /** "movie" or "show". */
    val kind: String,
    /** Why this is proposed, in one plain-language sentence. */
    val reason: String,
    /** 0.0 to 1.0; orders proposals within and across providers. */
    val confidence: Double,
    /** One line shown with the hero slot. */
    val tagline: String,
    /** True when openBackdrop(id) yields backdrop artwork. */
    val hasBackdrop: Boolean,
) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt(),
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readDouble(),
        parcel.readString() ?: "",
        parcel.readByte() != 0.toByte(),
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(title)
        dest.writeInt(year)
        dest.writeString(kind)
        dest.writeString(reason)
        dest.writeDouble(confidence)
        dest.writeString(tagline)
        dest.writeByte(if (hasBackdrop) 1 else 0)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<Proposal> {
        override fun createFromParcel(parcel: Parcel): Proposal = Proposal(parcel)
        override fun newArray(size: Int): Array<Proposal?> = arrayOfNulls(size)
    }
}

/** The published recommendation providers contract, recommendation/1 (M2.6). */
object RecommendationContract {
    const val API = "recommendation/1"
    const val ACTION = "org.fireescape.plugin.RECOMMENDATION"

    /** 5 s: a local provider may scan the user's own media or history. */
    const val TIMEOUT_MS = 5_000L

    val kinds = setOf("movie", "show")

    /** Proposal list rules; throws IllegalArgumentException naming the broken rule. */
    fun validateProposals(proposals: List<Proposal>): List<Proposal> {
        val seen = mutableSetOf<String>()
        for (proposal in proposals) {
            require(proposal.id.isNotBlank()) { "proposal id is blank" }
            require(proposal.title.isNotBlank()) { "proposal title is blank for ${proposal.id}" }
            require(proposal.reason.isNotBlank()) { "proposal reason is blank for ${proposal.id}" }
            require(proposal.kind in kinds) { "proposal kind must be movie or show, got '${proposal.kind}'" }
            require(proposal.confidence in 0.0..1.0) {
                "proposal confidence must be between 0 and 1, got ${proposal.confidence} for ${proposal.id}"
            }
            require(seen.add(proposal.id)) { "duplicate proposal id ${proposal.id}" }
        }
        return proposals
    }
}
