package org.fireescape.launcher.setup

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** M2.9 L2: the setup screen is driven with the D-pad and Select only. */
@RunWith(RobolectricTestRunner::class)
class SetupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun selectExportsAndImports() {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            SetupScreen(
                status = "ready",
                onExport = { calls.add("export") },
                onImport = { calls.add("import") },
            )
        }
        composeRule.onNodeWithTag("setup_export").requestFocus()
        composeRule.onNodeWithTag("setup_export").performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithTag("setup_import").requestFocus()
        composeRule.onNodeWithTag("setup_import").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("export", "import"), calls)
    }
}
