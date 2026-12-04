package org.fireescape.launcher.trust

import android.content.pm.PackageManager
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.TrustedPublisher
import org.fireescape.model.TrustedPublisherPolicy
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * The user's trusted publishers, persisted as JSON in the settings store (the same
 * private file the other stores use). A publisher is added only through the deliberate
 * add screen; removing one disables every external provider it signs from the next call on.
 */
class TrustedPublisherStore(private val settings: SettingsStore) {

    fun list(): List<TrustedPublisher> {
        val raw = settings[KEY] ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                TrustedPublisher(
                    fingerprint = o.optString("fingerprint"),
                    name = o.optString("name"),
                    sourceUrl = o.optString("sourceUrl"),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Validates and stores a publisher, deduplicating by normalized fingerprint. Returns
     * null on success, or a plain-language reason the publisher was rejected.
     */
    fun add(publisher: TrustedPublisher): String? {
        TrustedPublisherPolicy.validate(publisher)?.let { return it }
        val fingerprint = TrustedPublisherPolicy.normalizeFingerprint(publisher.fingerprint)
            ?: return "Fingerprint must be 64 hexadecimal characters"
        val cleaned = publisher.copy(fingerprint = fingerprint)
        save(list().filterNot { it.fingerprint == fingerprint } + cleaned)
        return null
    }

    /** Removes the publisher with this fingerprint (normalized first), disabling its providers. */
    fun remove(fingerprint: String) {
        val normalized = TrustedPublisherPolicy.normalizeFingerprint(fingerprint) ?: fingerprint
        save(list().filterNot { it.fingerprint == normalized })
    }

    /** Whether any of a provider's signing fingerprints belongs to a trusted publisher. */
    fun isTrusted(signingFingerprints: Set<String>): Boolean =
        TrustedPublisherPolicy.isProviderTrusted(signingFingerprints, list())

    private fun save(publishers: List<TrustedPublisher>) {
        val array = JSONArray()
        publishers.forEach {
            array.put(
                JSONObject()
                    .put("fingerprint", it.fingerprint)
                    .put("name", it.name)
                    .put("sourceUrl", it.sourceUrl),
            )
        }
        settings.put(KEY, array.toString())
    }

    companion object {
        private const val KEY = "trusted_publishers"

        /**
         * The SHA-256 fingerprints of a package's signing certificates, normalized to
         * lowercase hex. Covers both the current signers and any rotation history so a
         * publisher trusted under either key is recognized.
         */
        fun signingFingerprintsFor(pm: PackageManager, packageName: String): Set<String> = try {
            val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signing = info.signingInfo ?: return emptySet()
            val signers = (signing.apkContentsSigners ?: emptyArray()) +
                (signing.signingCertificateHistory ?: emptyArray())
            signers.map { sha256(it.toByteArray()) }.toSet()
        } catch (e: PackageManager.NameNotFoundException) {
            emptySet()
        }

        private fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
