package org.fireescape.model

/**
 * A publisher the user has chosen to trust, identified by its signing-key fingerprint.
 * An external recommendation provider runs only while its publisher is on this list;
 * removing the publisher disables every provider it signs.
 */
data class TrustedPublisher(
    /** SHA-256 of the publisher's signing certificate, normalized to 64 lowercase hex chars. */
    val fingerprint: String,
    val name: String,
    val sourceUrl: String,
)

/**
 * The trusted-publisher rules from the external-services proposal. A fingerprint is the
 * SHA-256 of a signing certificate: 64 hex characters, shown to the user as colon-separated
 * uppercase pairs. The launcher never verifies a publisher's claims; trust is the user's call.
 */
object TrustedPublisherPolicy {

    /**
     * Strips whitespace and `:` separators, then requires exactly 64 hex characters.
     * Returns the lowercase 64-char form, or null when the raw value is not a fingerprint.
     */
    fun normalizeFingerprint(raw: String): String? {
        val cleaned = raw.filterNot { it.isWhitespace() || it == ':' }
        if (cleaned.length != 64) return null
        val isHex = cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (!isHex) return null
        return cleaned.lowercase()
    }

    /**
     * Renders a fingerprint for display as uppercase colon-separated pairs (`AA:BB:CC:...`).
     * Returns [fingerprint] unchanged when it is not a valid 64-char hex fingerprint.
     */
    fun formatFingerprint(fingerprint: String): String {
        val normalized = normalizeFingerprint(fingerprint) ?: return fingerprint
        return normalized.uppercase().chunked(2).joinToString(":")
    }

    /** Null when the publisher is well-formed, otherwise a plain-language reason it is not. */
    fun validate(publisher: TrustedPublisher): String? = when {
        normalizeFingerprint(publisher.fingerprint) == null ->
            "Fingerprint must be 64 hexadecimal characters"
        publisher.name.isBlank() -> "Name is required"
        !publisher.sourceUrl.startsWith("https://") -> "Source URL must start with https://"
        else -> null
    }

    /**
     * True when any of the provider's signing fingerprints matches a trusted publisher's.
     * Both sides are normalized first, so formatting differences never cause a miss.
     */
    fun isProviderTrusted(signingFingerprints: Set<String>, trusted: List<TrustedPublisher>): Boolean {
        val trustedSet = trusted.mapNotNull { normalizeFingerprint(it.fingerprint) }.toSet()
        return signingFingerprints.mapNotNull { normalizeFingerprint(it) }.any { it in trustedSet }
    }

    /**
     * What an external provider signed by a trusted publisher could receive, in plain
     * language, shown on the deliberate add-publisher screen. Watch history never crosses
     * the external boundary, and ratings require a separate per-provider grant.
     */
    fun possibleDataForPublisher(): List<String> = listOf(
        "Candidate pool (default)",
        "Your ratings (only if explicitly granted per provider)",
        "Watch history is never sent to external providers",
    )
}
