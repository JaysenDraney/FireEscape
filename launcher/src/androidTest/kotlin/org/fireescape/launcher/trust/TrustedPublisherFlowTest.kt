package org.fireescape.launcher.trust

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fireescape.launcher.MainActivity
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.TrustedPublisher
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * M3.1 L4: an external provider runs only while its publisher is trusted. Adding the
 * real signing fingerprint enables it and the handover lands in the data log; removing
 * the publisher disables it again from the next start on.
 */
@RunWith(AndroidJUnit4::class)
class TrustedPublisherFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    companion object {
        private const val PROVIDER = "org.fireescape.reference.recommendation"

        /** Start clean: drop the publishers and data log persisted by earlier runs. */
        @JvmStatic
        @BeforeClass
        fun clearPersistedState() {
            val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand(
                    "run-as org.fireescape.launcher rm -f files/settings.properties files/data-log.json",
                )
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
        }
    }

    @Test
    fun externalProviderRunsOnlyWhileItsPublisherIsTrusted() {
        // Untrusted: the local provider answers; the external one never reaches the screen.
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Local pick at CANDIDATE_POOL").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            rule.onAllNodesWithText("External pick at CANDIDATE_POOL").fetchSemanticsNodes().isEmpty(),
        )

        // Trust the publisher under its real signing fingerprint (the test shares the
        // launcher's process, so it can write the settings file directly), then return.
        val fingerprints = TrustedPublisherStore.signingFingerprintsFor(
            rule.activity.packageManager,
            PROVIDER,
        )
        assertTrue(fingerprints.isNotEmpty())
        val store = TrustedPublisherStore(SettingsStore(File(rule.activity.filesDir, "settings.properties")))
        fingerprints.forEach { fingerprint ->
            assertNull(
                store.add(
                    TrustedPublisher(
                        fingerprint = fingerprint,
                        name = "FireEscape reference",
                        sourceUrl = "https://github.com/JaysenDraney/FireEscape",
                    ),
                ),
            )
        }
        rule.activityRule.scenario.recreate()

        // Trusted: the external proposal appears, and every handover is in the data log.
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("External pick at CANDIDATE_POOL").fetchSemanticsNodes().isNotEmpty()
        }
        val log = DataLogStore(File(rule.activity.filesDir, "data-log.json")).list()
        assertTrue(log.any { it.providerPackage == PROVIDER })

        // Removing the publisher disables its providers from the next start on.
        fingerprints.forEach { store.remove(it) }
        rule.activityRule.scenario.recreate()
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Local pick at CANDIDATE_POOL").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            rule.onAllNodesWithText("External pick at CANDIDATE_POOL").fetchSemanticsNodes().isEmpty(),
        )
    }
}
