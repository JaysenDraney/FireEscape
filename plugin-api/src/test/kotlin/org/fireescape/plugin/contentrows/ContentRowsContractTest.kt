package org.fireescape.plugin.contentrows

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.3 L1: contract parsing rules for content row card lists. */
class ContentRowsContractTest {

    private fun card(id: String, title: String = "Title $id", credit: String = "") =
        ContentCard(id, title, "Subtitle $id", credit, hasImage = false)

    private fun expectRejection(fragment: String, cards: List<ContentCard>) {
        try {
            ContentRowsContract.validateCards(cards)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validCardsPass() {
        val cards = listOf(card("a", credit = "Data: sample feed"), card("b"))
        assertEquals(cards, ContentRowsContract.validateCards(cards))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("id is blank", listOf(card(" ")))
    }

    @Test
    fun blankTitleIsRejected() {
        expectRejection("title is blank", listOf(card("a", title = " ")))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate card id", listOf(card("a"), card("a")))
    }

    @Test
    fun emptyListIsStructurallyValid() {
        assertEquals(emptyList<ContentCard>(), ContentRowsContract.validateCards(emptyList()))
    }
}
