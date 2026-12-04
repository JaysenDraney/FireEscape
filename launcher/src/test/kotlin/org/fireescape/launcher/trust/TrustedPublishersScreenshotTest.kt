package org.fireescape.launcher.trust

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.fireescape.model.DataHandover
import org.fireescape.model.DataLevel
import org.fireescape.model.TrustedPublisher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** M3.1 L3: the trusted-publisher list, the deliberate add screen and the data log. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class TrustedPublishersScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val fingerprintA = "0123456789abcdef".repeat(4)
    private val fingerprintB = "fedcba9876543210".repeat(4)

    @Test
    fun trustedPublishers() {
        composeRule.setContent {
            TrustedPublishersScreen(
                publishers = listOf(
                    TrustedPublisher(fingerprintA, "Example Publisher", "https://example.org"),
                    TrustedPublisher(fingerprintB, "Public Domain Picks", "https://example.net"),
                ),
                onAddClick = {},
                onRemove = {},
                onOpenLog = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/TrustedPublishers.png")
    }

    @Test
    fun addPublisher() {
        composeRule.setContent {
            AddPublisherScreen(
                candidate = TrustedPublisher(fingerprintA, "Example Publisher", "https://example.org"),
                onConfirm = {},
                onCancel = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/AddPublisher.png")
    }

    @Test
    fun dataLog() {
        composeRule.setContent {
            DataLogScreen(
                entries = listOf(
                    DataHandover(
                        "org.fireescape.reference.recommendation",
                        "Local Picks",
                        DataLevel.PLUS_WATCH_HISTORY,
                        "2026-12-03T18:42:11Z",
                    ),
                    DataHandover(
                        "org.fireescape.reference.recommendation",
                        "Local Picks",
                        DataLevel.PLUS_RATINGS,
                        "2026-12-03T18:40:02Z",
                    ),
                    DataHandover(
                        "org.example.external",
                        "External Pick",
                        DataLevel.CANDIDATE_POOL,
                        "2026-12-03T18:38:47Z",
                    ),
                ),
                onBack = {},
            )
        }
        composeRule.onRoot().captureRoboImage("src/screenshots/DataLog.png")
    }
}
