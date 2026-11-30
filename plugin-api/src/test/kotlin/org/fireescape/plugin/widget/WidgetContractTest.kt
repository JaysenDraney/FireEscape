package org.fireescape.plugin.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.7 L1: widget list rules. */
class WidgetContractTest {

    private fun widget(id: String, label: String = "Label $id") = WidgetInfo(id, label)

    private fun expectRejection(fragment: String, widgets: List<WidgetInfo>) {
        try {
            WidgetContract.validateWidgets(widgets)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validWidgetsPass() {
        val widgets = listOf(widget("clock"), widget("weather"))
        assertEquals(widgets, WidgetContract.validateWidgets(widgets))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("widget id is blank", listOf(widget(" ")))
    }

    @Test
    fun blankLabelIsRejected() {
        expectRejection("label is blank", listOf(widget("clock", label = " ")))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate widget id", listOf(widget("clock"), widget("clock")))
    }

    @Test
    fun emptyListIsStructurallyValid() {
        assertEquals(emptyList<WidgetInfo>(), WidgetContract.validateWidgets(emptyList()))
    }
}
