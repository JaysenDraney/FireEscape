package org.fireescape.launcher.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.fireescape.plugin.availability.WatchOption
import org.fireescape.plugin.catalog.CatalogTitle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith

/** M2.4 L2: search is typed and completed with the D-pad and Select only. */
@RunWith(RobolectricTestRunner::class)
class SearchScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    private fun show(onKeys: MutableList<String>? = null) {
        var query by mutableStateOf("")
        composeRule.setContent {
            SearchScreen(
                query = query,
                results = if (query == "as") {
                    listOf(CatalogTitle("t1", "Sample Result", 2024, "movie", "test credit"))
                } else {
                    emptyList()
                },
                onKey = { key ->
                    onKeys?.add(key)
                    query = when (key) {
                        "space" -> "$query "
                        "delete" -> query.dropLast(1)
                        "clear" -> ""
                        else -> "$query$key"
                    }
                },
            )
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun typingWithSelectUpdatesQueryAndShowsResults() {
        val pressed = mutableListOf<String>()
        show(pressed)

        composeRule.onNodeWithTag("key_a").requestFocus()
        composeRule.onNodeWithTag("key_a").performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithTag("key_s").requestFocus()
        composeRule.onNodeWithTag("key_s").performKeyInput { pressKey(Key.Enter) }

        composeRule.onNodeWithTag("search_query").assertTextContains("as")
        composeRule.onNodeWithTag("result_0").assertExists()
        assertEquals(listOf("a", "s"), pressed)

        // Del drops the last character and the results go with it.
        composeRule.onNodeWithTag("key_delete").requestFocus()
        composeRule.onNodeWithTag("key_delete").performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithTag("search_query").assertTextContains("a")
        composeRule.onAllNodesWithTag("result_0").fetchSemanticsNodes().let {
            org.junit.Assert.assertTrue("stale results still shown", it.isEmpty())
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun selectingAResultShowsWatchOptionsAndSelectingOneHandsOverTheIntent() {
        var query by mutableStateOf("")
        var selected by mutableStateOf<CatalogTitle?>(null)
        val watched = mutableListOf<WatchOption>()
        val option = WatchOption("w1", "Spike Sample", "free", android.content.Intent("org.fireescape.OPEN"))
        composeRule.setContent {
            SearchScreen(
                query = query,
                results = if (query == "as") {
                    listOf(CatalogTitle("t1", "Sample Result", 2024, "movie", "test credit"))
                } else {
                    emptyList()
                },
                onKey = { key ->
                    query = when (key) {
                        "space" -> "$query "
                        "delete" -> query.dropLast(1)
                        "clear" -> ""
                        else -> "$query$key"
                    }
                },
                selected = selected,
                options = if (selected != null) listOf(option) else emptyList(),
                onSelect = { selected = it },
                onWatch = { watched.add(it) },
            )
        }

        composeRule.onNodeWithTag("key_a").requestFocus()
        composeRule.onNodeWithTag("key_a").performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithTag("key_s").requestFocus()
        composeRule.onNodeWithTag("key_s").performKeyInput { pressKey(Key.Enter) }

        // Selecting a result asks how to watch it; the options appear.
        composeRule.onNodeWithTag("result_0").requestFocus()
        composeRule.onNodeWithTag("result_0").performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithTag("watch_title").assertTextContains("Watch: Sample Result")
        composeRule.onNodeWithTag("watch_0").assertExists()

        // Selecting an option hands its intent to the launcher; nothing opens itself.
        composeRule.onNodeWithTag("watch_0").requestFocus()
        composeRule.onNodeWithTag("watch_0").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf(option), watched)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dPadMovesAcrossTheKeyboard() {
        show()
        composeRule.onNodeWithTag("key_a").requestFocus()
        composeRule.onNodeWithTag("key_a").performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.onNodeWithTag("key_s").assertIsFocused()
        composeRule.onNodeWithTag("key_s").performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.onNodeWithTag("key_w").assertIsFocused()
    }
}
