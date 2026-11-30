package org.fireescape.plugin.recommendation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.6 L1: proposal rules for the recommendation contract. */
class RecommendationContractTest {

    private fun proposal(
        id: String,
        reason: String = "Because you liked tests",
        confidence: Double = 0.5,
        kind: String = "movie",
    ) = Proposal(id, "Title $id", 2020, kind, reason, confidence, "A tagline", false)

    private fun expectRejection(fragment: String, proposals: List<Proposal>) {
        try {
            RecommendationContract.validateProposals(proposals)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validProposalsPass() {
        val proposals = listOf(proposal("a"), proposal("b", kind = "show"))
        assertEquals(proposals, RecommendationContract.validateProposals(proposals))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("proposal id is blank", listOf(proposal(" ")))
    }

    @Test
    fun blankTitleIsRejected() {
        expectRejection("title is blank", listOf(proposal("a").copy(title = " ")))
    }

    @Test
    fun blankReasonIsRejected() {
        expectRejection("reason is blank", listOf(proposal("a", reason = " ")))
    }

    @Test
    fun unknownKindIsRejected() {
        expectRejection("kind must be movie or show", listOf(proposal("a", kind = "game")))
    }

    @Test
    fun confidenceAboveOneIsRejected() {
        expectRejection("confidence must be between 0 and 1", listOf(proposal("a", confidence = 1.5)))
    }

    @Test
    fun negativeConfidenceIsRejected() {
        expectRejection("confidence must be between 0 and 1", listOf(proposal("a", confidence = -0.1)))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate proposal id", listOf(proposal("a"), proposal("a")))
    }
}
