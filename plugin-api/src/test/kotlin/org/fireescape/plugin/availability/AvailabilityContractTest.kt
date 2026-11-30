package org.fireescape.plugin.availability

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.5 L1: availability option rules and deep-link template filling. */
class AvailabilityContractTest {

    private fun option(id: String, service: String = "Svc", kind: String = "free") =
        WatchOption(id, service, kind, Intent(Intent.ACTION_VIEW))

    private fun expectRejection(fragment: String, options: List<WatchOption>) {
        try {
            AvailabilityContract.validateOptions(options)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validOptionsPass() {
        val options = listOf(option("a"), option("b", kind = "rent"))
        assertEquals(options, AvailabilityContract.validateOptions(options))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("option id is blank", listOf(option(" ")))
    }

    @Test
    fun blankServiceIsRejected() {
        expectRejection("service is blank", listOf(option("a", service = " ")))
    }

    @Test
    fun unknownKindIsRejected() {
        expectRejection("kind must be included, rent, buy or free", listOf(option("a", kind = "steal")))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate option id", listOf(option("a"), option("a")))
    }

    @Test
    fun templateFillsWithEncodedValues() {
        val filled = AvailabilityContract.fillTemplate(
            "myapp://title/{id}?q={name}&y={year}",
            mapOf("id" to "moon-trip", "name" to "A Trip to the Moon", "year" to "1902"),
        )
        assertEquals("myapp://title/moon-trip?q=A%20Trip%20to%20the%20Moon&y=1902", filled)
    }

    @Test
    fun templateWithoutValueNamesTheVariable() {
        try {
            AvailabilityContract.fillTemplate("myapp://title/{id}", emptyMap())
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("'id'"))
        }
    }

    @Test
    fun templateWithoutPlaceholdersIsUnchanged() {
        assertEquals("myapp://home", AvailabilityContract.fillTemplate("myapp://home", emptyMap()))
    }
}
