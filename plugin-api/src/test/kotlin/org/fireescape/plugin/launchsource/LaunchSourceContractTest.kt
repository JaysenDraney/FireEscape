package org.fireescape.plugin.launchsource

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M1.2 L1: contract item parsing rules. */
class LaunchSourceContractTest {

    @Test
    fun validItemsPass() {
        val items = listOf(LaunchItem("display", "Display"), LaunchItem("sound", "Sound"))
        assertEquals(items, LaunchSourceContract.validateItems(items))
    }

    @Test
    fun blankIdIsRejected() {
        try {
            LaunchSourceContract.validateItems(listOf(LaunchItem(" ", "Display")))
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("id is blank"))
        }
    }

    @Test
    fun blankLabelIsRejected() {
        try {
            LaunchSourceContract.validateItems(listOf(LaunchItem("display", "")))
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("label is blank"))
        }
    }

    @Test
    fun duplicateIdsAreRejected() {
        try {
            LaunchSourceContract.validateItems(listOf(LaunchItem("a", "A"), LaunchItem("a", "B")))
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("duplicate item id"))
        }
    }

    @Test
    fun emptyListIsStructurallyValid() {
        assertEquals(emptyList<LaunchItem>(), LaunchSourceContract.validateItems(emptyList()))
    }
}
