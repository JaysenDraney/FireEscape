package org.fireescape.launcher.rows

import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.RowOverride
import org.json.JSONArray
import org.json.JSONObject

/** Per-row user setup: default priority, confidence floor, order and visibility. */
data class RowSetup(
    val slot: String,
    val defaultPriority: Int?,
    val floor: Double?,
    val hidden: Boolean,
)

/** Persists row setups and manual overrides in the settings store. */
class ScheduleStore(private val settings: SettingsStore) {

    fun setups(): List<RowSetup> {
        val raw = settings[KEY_SETUPS] ?: return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            RowSetup(
                slot = o.getString("slot"),
                defaultPriority = if (o.isNull("priority")) null else o.getInt("priority"),
                floor = if (o.isNull("floor")) null else o.getDouble("floor"),
                hidden = o.getBoolean("hidden"),
            )
        }
    }

    fun saveSetups(setups: List<RowSetup>) {
        val array = JSONArray()
        setups.forEach { s ->
            array.put(
                JSONObject()
                    .put("slot", s.slot)
                    .put("priority", s.defaultPriority)
                    .put("floor", s.floor)
                    .put("hidden", s.hidden),
            )
        }
        settings.put(KEY_SETUPS, array.toString())
    }

    fun overrides(): List<RowOverride> {
        val raw = settings[KEY_OVERRIDES] ?: return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            RowOverride(o.getInt("row"), o.getString("binding"), o.getString("signature"))
        }
    }

    fun saveOverrides(overrides: List<RowOverride>) {
        val array = JSONArray()
        overrides.forEach { o ->
            array.put(
                JSONObject()
                    .put("row", o.rowIndex)
                    .put("binding", o.bindingId)
                    .put("signature", o.signature),
            )
        }
        settings.put(KEY_OVERRIDES, array.toString())
    }

    private companion object {
        const val KEY_SETUPS = "row.setups"
        const val KEY_OVERRIDES = "row.overrides"
    }
}
