package org.fireescape.launcher.rows

import org.fireescape.model.RowOverride
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** The whole row setup as one portable file (M2.9). */
data class SetupFile(
    val packId: String,
    val setups: List<RowSetup>,
    val overrides: List<RowOverride>,
)

/**
 * Encodes and decodes the setup file. The format is published as a JSON Schema in
 * docs/schema/setup.schema.json so the file can be edited on a PC or phone. Decoding
 * validates everything and throws IllegalArgumentException naming the problem; the
 * launcher then keeps the current setup untouched.
 */
object SetupCodec {
    const val VERSION = 1

    fun encode(file: SetupFile): String = JSONObject()
        .put("version", VERSION)
        .put("pack", file.packId)
        .put(
            "setups",
            JSONArray().also { array ->
                file.setups.forEach { s ->
                    array.put(
                        JSONObject()
                            .put("slot", s.slot)
                            .put("priority", s.defaultPriority)
                            .put("floor", s.floor)
                            .put("hidden", s.hidden),
                    )
                }
            },
        )
        .put(
            "overrides",
            JSONArray().also { array ->
                file.overrides.forEach { o ->
                    array.put(
                        JSONObject()
                            .put("row", o.rowIndex)
                            .put("binding", o.bindingId)
                            .put("signature", o.signature),
                    )
                }
            },
        )
        .toString(2)

    fun decode(json: String): SetupFile {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw IllegalArgumentException("not valid JSON: ${e.message}")
        }
        val version = root.optInt("version", -1)
        require(version == VERSION) { "unsupported setup file version $version, expected $VERSION" }
        val pack = root.optString("pack", "")
        require(pack.isNotBlank()) { "setup file has no pack id" }
        val setups = mutableListOf<RowSetup>()
        val setupsArray = root.optJSONArray("setups")
            ?: throw IllegalArgumentException("setup file has no setups array")
        for (i in 0 until setupsArray.length()) {
            val o = setupsArray.optJSONObject(i)
                ?: throw IllegalArgumentException("setups[$i] is not an object")
            val slot = o.optString("slot", "")
            require(slot.isNotBlank()) { "setups[$i] has no slot" }
            val priority = if (o.isNull("priority") || !o.has("priority")) {
                null
            } else {
                val p = o.optInt("priority", -1)
                require(p in 1..9) { "setups[$i] priority must be 1-9 or null, got $p" }
                p
            }
            val floor = if (o.isNull("floor") || !o.has("floor")) {
                null
            } else {
                val f = o.optDouble("floor", Double.NaN)
                require(!f.isNaN() && f in 0.0..1.0) { "setups[$i] floor must be 0-1 or null, got $f" }
                f
            }
            if (!o.has("hidden") || o.opt("hidden") !is Boolean) {
                throw IllegalArgumentException("setups[$i] hidden must be true or false")
            }
            setups.add(RowSetup(slot, priority, floor, o.getBoolean("hidden")))
        }
        val overrides = mutableListOf<RowOverride>()
        val overridesArray = root.optJSONArray("overrides") ?: JSONArray()
        for (i in 0 until overridesArray.length()) {
            val o = overridesArray.optJSONObject(i)
                ?: throw IllegalArgumentException("overrides[$i] is not an object")
            val row = o.optInt("row", -1)
            require(row >= 0) { "overrides[$i] row must be 0 or more, got $row" }
            val binding = o.optString("binding", "")
            require(binding.isNotBlank()) { "overrides[$i] has no binding" }
            val signature = o.optString("signature", "")
            require(signature.isNotBlank()) { "overrides[$i] has no signature" }
            overrides.add(RowOverride(row, binding, signature))
        }
        return SetupFile(pack, setups, overrides)
    }
}
