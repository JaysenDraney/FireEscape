package org.fireescape.launcher.rows

import org.fireescape.model.RowOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.9 L1: setup file round trip and invalid-file rejection. */
class SetupCodecTest {

    private val file = SetupFile(
        packId = "sea-glass",
        setups = listOf(
            RowSetup("apps", 1, null, false),
            RowSetup("launchsource", 7, 0.5, true),
        ),
        overrides = listOf(RowOverride(0, "launchsource", "apps=1,launchsource=7")),
    )

    private fun expectRejection(fragment: String, json: String) {
        try {
            SetupCodec.decode(json)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun roundTripKeepsEveryField() {
        assertEquals(file, SetupCodec.decode(SetupCodec.encode(file)))
    }

    @Test
    fun emptySetupRoundTrips() {
        val empty = SetupFile("dark-default", emptyList(), emptyList())
        assertEquals(empty, SetupCodec.decode(SetupCodec.encode(empty)))
    }

    @Test
    fun garbageIsRejectedAsJson() {
        expectRejection("not valid JSON", "this is not json")
    }

    @Test
    fun missingVersionIsRejected() {
        expectRejection("version", """{"pack":"a","setups":[]}""")
    }

    @Test
    fun futureVersionIsRejected() {
        expectRejection("version", """{"version":2,"pack":"a","setups":[]}""")
    }

    @Test
    fun missingPackIsRejected() {
        expectRejection("pack", """{"version":1,"setups":[]}""")
    }

    @Test
    fun missingSetupsArrayIsRejected() {
        expectRejection("setups", """{"version":1,"pack":"a"}""")
    }

    @Test
    fun blankSlotIsRejected() {
        expectRejection("no slot", """{"version":1,"pack":"a","setups":[{"slot":" ","hidden":false}]}""")
    }

    @Test
    fun priorityAboveNineIsRejected() {
        expectRejection(
            "priority",
            """{"version":1,"pack":"a","setups":[{"slot":"apps","priority":10,"hidden":false}]}""",
        )
    }

    @Test
    fun floorAboveOneIsRejected() {
        expectRejection(
            "floor",
            """{"version":1,"pack":"a","setups":[{"slot":"apps","floor":2,"hidden":false}]}""",
        )
    }

    @Test
    fun missingHiddenIsRejected() {
        expectRejection("hidden", """{"version":1,"pack":"a","setups":[{"slot":"apps"}]}""")
    }

    @Test
    fun negativeOverrideRowIsRejected() {
        expectRejection(
            "row",
            """{"version":1,"pack":"a","setups":[],"overrides":[{"row":-1,"binding":"b","signature":"s"}]}""",
        )
    }

    @Test
    fun overrideWithoutSignatureIsRejected() {
        expectRejection(
            "signature",
            """{"version":1,"pack":"a","setups":[],"overrides":[{"row":0,"binding":"b","signature":" "}]}""",
        )
    }
}
