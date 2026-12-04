package org.fireescape.launcher.trust

import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.TrustedPublisher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** M3.1 L1: trusted publishers persist, dedup by fingerprint, and reject invalid entries. */
class TrustedPublisherStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fingerprint = "0123456789abcdef".repeat(4)
    private val otherFingerprint = "fedcba9876543210".repeat(4)

    private fun settingsFile() = folder.newFile("settings.properties")

    private fun publisher(
        fingerprint: String = this.fingerprint,
        name: String = "Example Publisher",
    ) = TrustedPublisher(fingerprint, name, "https://example.org")

    @Test
    fun addThenListRoundTrip() {
        val store = TrustedPublisherStore(SettingsStore(settingsFile()))
        assertNull(store.add(publisher()))
        assertEquals(listOf(publisher()), store.list())
    }

    @Test
    fun addDeduplicatesByNormalizedFingerprint() {
        val store = TrustedPublisherStore(SettingsStore(settingsFile()))
        assertNull(store.add(publisher()))
        val formatted = fingerprint.uppercase().chunked(2).joinToString(":")
        assertNull(store.add(publisher(fingerprint = formatted, name = "Same Publisher")))
        val listed = store.list()
        assertEquals(1, listed.size)
        assertEquals(fingerprint, listed[0].fingerprint)
    }

    @Test
    fun invalidPublisherIsRejectedAndNotSaved() {
        val store = TrustedPublisherStore(SettingsStore(settingsFile()))
        assertEquals(
            "Fingerprint must be 64 hexadecimal characters",
            store.add(publisher(fingerprint = "abc123")),
        )
        assertEquals("Name is required", store.add(publisher(name = " ")))
        assertEquals(
            "Source URL must start with https://",
            store.add(TrustedPublisher(fingerprint, "Example Publisher", "http://example.org")),
        )
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun isTrustedMatchesRegardlessOfFormatting() {
        val store = TrustedPublisherStore(SettingsStore(settingsFile()))
        assertFalse(store.isTrusted(setOf(fingerprint)))
        assertNull(store.add(publisher()))
        val formatted = fingerprint.uppercase().chunked(2).joinToString(":")
        assertTrue(store.isTrusted(setOf(formatted)))
        assertTrue(store.isTrusted(setOf(otherFingerprint, fingerprint)))
    }

    @Test
    fun removeDisablesTrust() {
        val store = TrustedPublisherStore(SettingsStore(settingsFile()))
        assertNull(store.add(publisher()))
        store.remove(fingerprint)
        assertTrue(store.list().isEmpty())
        assertFalse(store.isTrusted(setOf(fingerprint)))
    }

    @Test
    fun publishersSurviveAFreshStoreInstance() {
        val file = settingsFile()
        TrustedPublisherStore(SettingsStore(file)).add(publisher())
        val reopened = TrustedPublisherStore(SettingsStore(file))
        assertEquals(listOf(publisher()), reopened.list())
        assertTrue(reopened.isTrusted(setOf(fingerprint)))
    }
}
