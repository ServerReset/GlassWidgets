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
}
