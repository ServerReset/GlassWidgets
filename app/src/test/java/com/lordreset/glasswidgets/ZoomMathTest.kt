package com.lordreset.glasswidgets

import androidx.compose.ui.geometry.Offset
import com.lordreset.glasswidgets.ui.screens.ZoomMath
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomMathTest {
    @Test
    fun `pinch in zooms and pinch out is clamped at 1x`() {
        assertEquals(1.8f, ZoomMath.nextScale(1f, 1.8f), 0.001f)
        assertEquals(1f, ZoomMath.nextScale(1.8f, 0.1f), 0.001f)
    }

    @Test
    fun `pinch is clamped at the maximum`() {
        assertEquals(ZoomMath.MAX_SCALE, ZoomMath.nextScale(4f, 2f), 0.001f)
        assertEquals(ZoomMath.MAX_SCALE, ZoomMath.nextScale(ZoomMath.MAX_SCALE, 3f), 0.001f)
    }

    @Test
    fun `pan accumulates while zoomed and resets at 1x`() {
        val panned = ZoomMath.nextOffset(2f, Offset(10f, 5f), Offset(20f, -5f))
        assertEquals(Offset(30f, 0f), panned)
        assertEquals(Offset.Zero, ZoomMath.nextOffset(1f, Offset(10f, 5f), Offset(20f, -5f)))
    }

    @Test
    fun `double tap toggles between reset and zoom`() {
        assertEquals(ZoomMath.DOUBLE_TAP_SCALE, ZoomMath.doubleTapTarget(1f), 0.001f)
        assertEquals(1f, ZoomMath.doubleTapTarget(ZoomMath.DOUBLE_TAP_SCALE), 0.001f)
        assertEquals(1f, ZoomMath.doubleTapTarget(3f), 0.001f)
    }
}
