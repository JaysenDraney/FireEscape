package org.fireescape.launcher

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2.6 L4: the reference recommendation provider receives only the granted data
 * level — the candidate pool with nothing granted, watch history once granted — and
 * the reason travels with every proposal onto the screen.
 */
@RunWith(AndroidJUnit4::class)
class RecommendationDataLevelTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    companion object {
        /** Start from a clean grant state: drop settings persisted by earlier runs. */
        @JvmStatic
        @org.junit.BeforeClass
        fun clearPersistedState() {
            val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("run-as org.fireescape.launcher rm -f files/settings.properties")
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
        }
    }

    @Test
    fun providerReceivesOnlyTheGrantedLevel() {
        // Nothing granted: the provider is asked at the candidate pool, and every
        // proposal shows its reason on the card.
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Local pick at CANDIDATE_POOL").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("hero").assertExists()

        // Grant watch history in the settings store (the test shares the launcher's
        // process, so it can write the file directly), come back, and the provider is
        // asked at exactly that level — never above it.
        java.io.File(rule.activity.filesDir, "settings.properties")
            .appendText("grant.org.fireescape.reference.recommendation.WATCH_HISTORY=1\n")
        rule.activityRule.scenario.recreate()
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Local pick at PLUS_WATCH_HISTORY").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("hero").assertExists()
    }
}
