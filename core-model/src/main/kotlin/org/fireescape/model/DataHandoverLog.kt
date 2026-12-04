package org.fireescape.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * One recorded handover: which provider received data, at which level, and when. The
 * launcher writes an entry every time it hands a request to a recommendation provider,
 * so the user can see exactly what left the device.
 */
data class DataHandover(
    val providerPackage: String,
    val providerName: String,
    val dataLevel: DataLevel,
    val timestampIso: String,
)

/**
 * The data-log rules: newest first, capped so the file stays small, and resilient to a
 * corrupt file (a broken log reads back empty rather than crashing the settings screen).
 */
object DataHandoverPolicy {
    /** The log keeps at most this many entries; older ones fall off the end. */
    const val MAX_ENTRIES = 200

    /** Prepends [entry] (newest first) and trims the result to [maxEntries]. */
    fun record(
        existing: List<DataHandover>,
        entry: DataHandover,
        maxEntries: Int = MAX_ENTRIES,
    ): List<DataHandover> = (listOf(entry) + existing).take(maxEntries)

    fun toJson(entries: List<DataHandover>): String {
        val array = JSONArray()
        entries.forEach {
            array.put(
                JSONObject()
                    .put("providerPackage", it.providerPackage)
                    .put("providerName", it.providerName)
                    .put("dataLevel", it.dataLevel.name)
                    .put("timestampIso", it.timestampIso),
            )
        }
        return array.toString()
    }

    /** Parses the log; corrupt or unreadable JSON returns an empty list, never throws. */
    fun fromJson(raw: String): List<DataHandover> = try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val level = runCatching { DataLevel.valueOf(o.getString("dataLevel")) }.getOrNull()
                ?: return@mapNotNull null
            DataHandover(
                providerPackage = o.getString("providerPackage"),
                providerName = o.getString("providerName"),
                dataLevel = level,
                timestampIso = o.getString("timestampIso"),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}
