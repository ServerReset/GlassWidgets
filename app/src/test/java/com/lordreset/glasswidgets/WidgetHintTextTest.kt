package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.widget.WidgetHints
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetHintTextTest {
    @Test
    fun `missing permission asks for access`() {
        assertEquals(
            "Allow media access in GlassWidgets to see imports.",
            WidgetHints.mediaHintText(false),
        )
    }

    @Test
    fun `granted permission explains the empty strip`() {
        assertEquals(
            "No imports yet. Photos and videos the glasses send appear here.",
            WidgetHints.mediaHintText(true),
        )
    }

    @Test
    fun `updated line carries the time, count and stale marker`() {
        assertEquals(
            "Updated 9:41 AM · Tap to open",
            WidgetHints.updatedLine("9:41 AM", 0, false),
        )
        assertEquals(
            "Updated 9:41 AM · 3 from glasses · Tap to open",
            WidgetHints.updatedLine("9:41 AM", 3, false),
        )
        assertEquals(
            "Updated 8:02 AM · 1 from glasses · may be stale · Tap to open",
            WidgetHints.updatedLine("8:02 AM", 1, true),
        )
    }
}
