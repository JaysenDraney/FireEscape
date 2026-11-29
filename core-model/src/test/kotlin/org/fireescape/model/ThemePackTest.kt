package org.fireescape.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M1.3 L1: pack schema validation, executable content, contrast. */
class ThemePackTest {

    private fun packJson(extra: String = "") = """
        {
          "schemaVersion": 1,
          "id": "test-pack",
          "name": "Test Pack",
          "colors": {
            "background": "#101418",
            "surface": "#2A3440",
            "text": "#FFFFFF",
            "accent": "#6DB3F2"
          },
          "rows": [ { "slot": "apps" } ]$extra
        }
    """.trimIndent()

    private fun expectRejection(fragment: String, json: String = packJson()) {
        try {
            ThemePackFormat.parse(json)
            fail("expected rejection: $fragment")
        } catch (e: ThemePackException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validPackParses() {
        val pack = ThemePackFormat.parse(packJson())
        assertEquals("test-pack", pack.id)
        assertEquals("#101418", pack.colors["background"])
        assertEquals(listOf(RowSlot("apps", null)), pack.rows)
    }

    @Test
    fun missingColorIsRejected() {
        expectRejection("color 'accent'", packJson().replace("\"accent\": \"#6DB3F2\"", ""))
    }

    @Test
    fun malformedColorIsRejected() {
        expectRejection("#RRGGBB", packJson().replace("#101418", "dark"))
    }

    @Test
    fun executableKeyIsRejectedAnywhere() {
        expectRejection("forbidden key 'script'", packJson(", \"script\": \"doEvil()\""))
        expectRejection(
            "forbidden key 'code'",
            packJson().replace("\"rows\": [ { \"slot\": \"apps\" } ]", "\"rows\": [ { \"slot\": \"apps\", \"code\": \"x\" } ]"),
        )
    }

    @Test
    fun scriptUrlIsRejected() {
        expectRejection("script URL", packJson(", \"backgroundImage\": \"javascript:alert(1)\""))
    }

    @Test
    fun lowContrastIsRejected() {
        expectRejection("below 4.5", packJson().replace("#FFFFFF", "#777777"))
    }

    @Test
    fun contrastRatioMatchesWcag() {
        assertEquals(21.0, Contrast.ratio("#FFFFFF", "#000000"), 0.01)
        assertTrue(Contrast.ratio("#FFFFFF", "#101418") > 4.5)
    }

    @Test
    fun pathTraversalImageIsRejected() {
        expectRejection("plain image file name", packJson(", \"backgroundImage\": \"../evil.png\""))
    }

    @Test
    fun nonImageBackgroundIsRejected() {
        expectRejection("plain image file name", packJson(", \"backgroundImage\": \"payload.dex\""))
    }

    @Test
    fun badSchemaVersionIsRejected() {
        expectRejection("schemaVersion", packJson().replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"))
    }

    @Test
    fun typeScaleOutOfRangeIsRejected() {
        expectRejection("typeScale", packJson(", \"typeScale\": 3.0"))
    }
}
