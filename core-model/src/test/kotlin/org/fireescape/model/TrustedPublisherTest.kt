package org.fireescape.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** M3.1 L1: fingerprint normalization and display, publisher validation, trust matching. */
class TrustedPublisherTest {

    private val hex64 = "0123456789abcdef".repeat(4)

    private fun publisher(
        fingerprint: String = hex64,
        name: String = "Example Publisher",
        sourceUrl: String = "https://example.org",
    ) = TrustedPublisher(fingerprint, name, sourceUrl)

    @Test
    fun normalizeAcceptsPlainHex() {
        assertEquals(hex64, TrustedPublisherPolicy.normalizeFingerprint(hex64))
    }

    @Test
    fun normalizeAcceptsColonSeparatedUppercaseAndWhitespace() {
        val formatted = hex64.uppercase().chunked(2).joinToString(":")
        assertEquals(hex64, TrustedPublisherPolicy.normalizeFingerprint(formatted))
        val spaced = hex64.uppercase().chunked(2).joinToString(" ")
        assertEquals(hex64, TrustedPublisherPolicy.normalizeFingerprint(spaced))
        val mixed = "  ${formatted.take(5)}\n${formatted.drop(5)}  "
        assertEquals(hex64, TrustedPublisherPolicy.normalizeFingerprint(mixed))
    }

    @Test
    fun normalizeRejectsWrongLengthAndNonHex() {
        assertNull(TrustedPublisherPolicy.normalizeFingerprint(hex64.drop(1)))
        assertNull(TrustedPublisherPolicy.normalizeFingerprint(hex64 + "a"))
        assertNull(TrustedPublisherPolicy.normalizeFingerprint("z" + hex64.drop(1)))
        assertNull(TrustedPublisherPolicy.normalizeFingerprint(""))
    }

    @Test
    fun formatOutputsUppercaseColonSeparatedPairs() {
        val expected = hex64.uppercase().chunked(2).joinToString(":")
        assertEquals(expected, TrustedPublisherPolicy.formatFingerprint(hex64))
        // Already-formatted input normalizes first, so it formats identically.
        assertEquals(expected, TrustedPublisherPolicy.formatFingerprint(expected))
    }

    @Test
    fun formatLeavesNonFingerprintUnchanged() {
        assertEquals("not-a-fingerprint", TrustedPublisherPolicy.formatFingerprint("not-a-fingerprint"))
    }

    @Test
    fun validateRejectsBadFingerprint() {
        assertEquals(
            "Fingerprint must be 64 hexadecimal characters",
            TrustedPublisherPolicy.validate(publisher(fingerprint = "abc123")),
        )
    }

    @Test
    fun validateRejectsBlankName() {
        assertEquals("Name is required", TrustedPublisherPolicy.validate(publisher(name = "  ")))
    }

    @Test
    fun validateRejectsNonHttpsSourceUrl() {
        assertEquals(
            "Source URL must start with https://",
            TrustedPublisherPolicy.validate(publisher(sourceUrl = "http://example.org")),
        )
    }

    @Test
    fun validateAcceptsWellFormedPublisher() {
        assertNull(TrustedPublisherPolicy.validate(publisher()))
    }

    @Test
    fun isProviderTrustedMatchesRegardlessOfFormatting() {
        val trusted = listOf(publisher())
        val formatted = hex64.uppercase().chunked(2).joinToString(":")
        assertTrue(TrustedPublisherPolicy.isProviderTrusted(setOf(formatted), trusted))
        assertTrue(TrustedPublisherPolicy.isProviderTrusted(setOf(hex64), trusted))
    }

    @Test
    fun isProviderTrustedFalseWhenNoPublisherMatches() {
        assertFalse(TrustedPublisherPolicy.isProviderTrusted(setOf(hex64), emptyList()))
        val other = "fedcba9876543210".repeat(4)
        assertFalse(TrustedPublisherPolicy.isProviderTrusted(setOf(other), listOf(publisher())))
        assertFalse(TrustedPublisherPolicy.isProviderTrusted(emptySet(), listOf(publisher())))
        // Removing the publisher disables its providers: the list no longer matches.
        val afterRemoval = listOf(publisher()).filterNot { it.fingerprint == hex64 }
        assertFalse(TrustedPublisherPolicy.isProviderTrusted(setOf(hex64), afterRemoval))
    }
}
