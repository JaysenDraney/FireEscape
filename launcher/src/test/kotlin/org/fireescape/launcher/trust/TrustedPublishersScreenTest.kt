package org.fireescape.launcher.trust

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.fireescape.model.DataHandover
import org.fireescape.model.DataLevel
import org.fireescape.model.TrustedPublisher
import org.fireescape.model.TrustedPublisherPolicy
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** M3.1 L2: the trusted-publisher screens are operable with the D-pad and Select only. */
@RunWith(RobolectricTestRunner::class)
class TrustedPublishersScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val fingerprint = "0123456789abcdef".repeat(4)
    private val publisher = TrustedPublisher(fingerprint, "Example Publisher", "https://example.org")

    @Test
    fun addScreenNamesThePublisherAndWhatItCouldReceive() {
        composeRule.setContent { AddPublisherScreen(publisher, onConfirm = {}, onCancel = {}) }
        composeRule.onNodeWithText("Example Publisher").assertIsDisplayed()
        composeRule.onNodeWithText("https://example.org").assertIsDisplayed()
        // The fingerprint is shown to the user as colon-separated uppercase pairs.
        composeRule.onNodeWithTag("publisher_fingerprint").assertIsDisplayed()
        composeRule.onNodeWithText(TrustedPublisherPolicy.formatFingerprint(fingerprint))
            .assertIsDisplayed()
        // The possible-data disclosure lists every line in plain language.
        TrustedPublisherPolicy.possibleDataForPublisher().forEach { line ->
            composeRule.onNodeWithText("\u2022  $line").assertIsDisplayed()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun addScreenConfirmAndCancelWithSelect() {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            AddPublisherScreen(
                candidate = publisher,
                onConfirm = { calls.add("confirm") },
                onCancel = { calls.add("cancel") },
            )
        }
        composeRule.onNodeWithTag("publisher_confirm").requestFocus()
        composeRule.onNodeWithTag("publisher_confirm").performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithTag("publisher_cancel").requestFocus()
        composeRule.onNodeWithTag("publisher_cancel").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("confirm", "cancel"), calls)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun listScreenRemovesAPublisherWithSelect() {
        val removed = mutableListOf<String>()
        composeRule.setContent {
            TrustedPublishersScreen(
                publishers = listOf(publisher),
                onAddClick = {},
                onRemove = { removed.add(it) },
                onOpenLog = {},
            )
        }
        composeRule.onNodeWithText("Example Publisher").assertIsDisplayed()
        composeRule.onNodeWithTag("publisher_remove_0").requestFocus()
        composeRule.onNodeWithTag("publisher_remove_0").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf(fingerprint), removed)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun listScreenOpensTheDataLogWithSelect() {
        var opened = 0
        composeRule.setContent {
            TrustedPublishersScreen(
                publishers = emptyList(),
                onAddClick = {},
                onRemove = {},
                onOpenLog = { opened++ },
            )
        }
        composeRule.onNodeWithTag("no_publishers").assertIsDisplayed()
        composeRule.onNodeWithTag("open_data_log").requestFocus()
        composeRule.onNodeWithTag("open_data_log").performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, opened)
    }

    @Test
    fun dataLogScreenShowsRecordedHandovers() {
        val entries = listOf(
            DataHandover(
                "org.example.provider",
                "Example Provider",
                DataLevel.PLUS_WATCH_HISTORY,
                "2026-12-03T10:00:00Z",
            ),
        )
        composeRule.setContent { DataLogScreen(entries = entries, onBack = {}) }
        composeRule.onNodeWithTag("handover_0").assertIsDisplayed()
        composeRule.onNodeWithText("Example Provider").assertIsDisplayed()
        composeRule.onNodeWithText("org.example.provider").assertIsDisplayed()
        composeRule.onNodeWithText("PLUS_WATCH_HISTORY").assertIsDisplayed()
        composeRule.onNodeWithText("2026-12-03T10:00:00Z").assertIsDisplayed()
    }

    @Test
    fun dataLogScreenShowsEmptyState() {
        composeRule.setContent { DataLogScreen(entries = emptyList(), onBack = {}) }
        composeRule.onNodeWithTag("no_handovers").assertIsDisplayed()
    }
}
