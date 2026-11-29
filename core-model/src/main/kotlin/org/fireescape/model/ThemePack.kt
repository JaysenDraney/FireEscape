package org.fireescape.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** One row slot a pack lays out: a built-in slot or a plugin source. */
data class RowSlot(val slot: String, val source: String?)

/** A Tier 0 theme and layout pack: declarative JSON plus optional images, never code. */
data class ThemePack(
    val id: String,
    val name: String,
    val colors: Map<String, String>,
    val typeScale: Double,
    val rows: List<RowSlot>,
    val backgroundImage: String?,
)

class ThemePackException(message: String) : Exception(message)

object ThemePackFormat {
    const val SCHEMA_VERSION = 1

    /** WCAG AA normal text; the spec ratio every bundled pack must meet. */
    const val MIN_CONTRAST = 4.5

    val requiredColors = listOf("background", "surface", "text", "accent")

    /** Keys that would make a pack executable content. Rejected anywhere in the tree. */
    val forbiddenKeys = setOf(
        "script", "code", "exec", "executable", "dex", "classloader",
        "intent", "activity", "javascript", "shell", "command",
    )

    private val hexColor = Regex("#[0-9a-fA-F]{6}")
    private val packId = Regex("[a-z0-9][a-z0-9-]*")
    private val imageFile = Regex("[A-Za-z0-9._-]+\\.(png|jpg|jpeg|webp)")

    /** Parses and validates a pack; throws [ThemePackException] naming the broken rule. */
    fun parse(json: String): ThemePack {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw ThemePackException("pack is not a JSON object")
        }
        rejectExecutableContent(root, "$")
        if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw ThemePackException("schemaVersion must be $SCHEMA_VERSION")
        }
        val id = root.optString("id")
        if (!packId.matches(id)) throw ThemePackException("id must be lowercase kebab-case, got '$id'")
        val name = root.optString("name")
        if (name.isBlank()) throw ThemePackException("name is blank")

        val colorsJson = root.optJSONObject("colors")
            ?: throw ThemePackException("missing colors object")
        val colors = mutableMapOf<String, String>()
        for (key in requiredColors) {
            val value = colorsJson.optString(key)
            if (!hexColor.matches(value)) {
                throw ThemePackException("color '$key' must be #RRGGBB, got '$value'")
            }
            colors[key] = value.lowercase()
        }
        for (pair in listOf("text" to "background", "text" to "surface")) {
            val ratio = Contrast.ratio(colors.getValue(pair.first), colors.getValue(pair.second))
            if (ratio < MIN_CONTRAST) {
                throw ThemePackException(
                    "contrast ${"%.2f".format(ratio)} of ${pair.first} on ${pair.second} is below $MIN_CONTRAST",
                )
            }
        }

        val typeScale = root.optDouble("typeScale", 1.0)
        if (typeScale < 0.8 || typeScale > 1.4) {
            throw ThemePackException("typeScale must be between 0.8 and 1.4")
        }

        val rows = mutableListOf<RowSlot>()
        val rowsJson = root.optJSONArray("rows") ?: JSONArray()
        for (i in 0 until rowsJson.length()) {
            val row = rowsJson.optJSONObject(i)
                ?: throw ThemePackException("rows[$i] is not an object")
            val slot = row.optString("slot")
            if (slot.isBlank()) throw ThemePackException("rows[$i].slot is blank")
            rows.add(RowSlot(slot, row.optString("source").ifBlank { null }))
        }

        val backgroundImage = root.optString("backgroundImage").ifBlank { null }
        if (backgroundImage != null && !imageFile.matches(backgroundImage)) {
            throw ThemePackException("backgroundImage must be a plain image file name, got '$backgroundImage'")
        }

        return ThemePack(id, name, colors, typeScale, rows, backgroundImage)
    }

    private fun rejectExecutableContent(node: Any?, path: String) {
        when (node) {
            is JSONObject -> {
                for (key in node.keys()) {
                    if (key.lowercase() in forbiddenKeys) {
                        throw ThemePackException("executable content: forbidden key '$key' at $path")
                    }
                    rejectExecutableContent(node.get(key), "$path.$key")
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    rejectExecutableContent(node.get(i), "$path[$i]")
                }
            }
            is String -> {
                val lower = node.lowercase()
                if (lower.startsWith("javascript:") || lower.startsWith("data:text/html")) {
                    throw ThemePackException("executable content: script URL at $path")
                }
            }
        }
    }
}

/** WCAG relative luminance and contrast ratio. */
object Contrast {
    fun ratio(foreground: String, background: String): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    fun luminance(hex: String): Double {
        val value = hex.removePrefix("#").toLong(16)
        val channels = listOf(
            (value shr 16 and 0xFF) / 255.0,
            (value shr 8 and 0xFF) / 255.0,
            (value and 0xFF) / 255.0,
        ).map { c -> if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2]
    }
}
