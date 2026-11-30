package org.fireescape.plugin.idle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.8 L1: idle item list rules. */
class IdleContractTest {

    private fun item(id: String, kind: String = "still") = IdleItem(id, kind)

    private fun expectRejection(fragment: String, items: List<IdleItem>) {
        try {
            IdleContract.validateItems(items)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validItemsPass() {
        val items = listOf(item("a"), item("b", kind = "video"))
        assertEquals(items, IdleContract.validateItems(items))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("idle item id is blank", listOf(item(" ")))
    }

    @Test
    fun unknownKindIsRejected() {
        expectRejection("kind must be still or video", listOf(item("a", kind = "exe")))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate idle item id", listOf(item("a"), item("a")))
    }
}
