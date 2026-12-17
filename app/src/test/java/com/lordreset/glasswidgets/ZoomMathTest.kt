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
    fun `pan is clamped to the zoomed viewport`() {
        val w = 1000f
        val h = 2000f
        // at 2x the margin is 500 x 1000
        assertEquals(Offset(500f, 0f), ZoomMath.nextOffset(2f, Offset.Zero, Offset(900f, 0f), w, h))
        assertEquals(Offset(-500f, -1000f), ZoomMath.nextOffset(2f, Offset.Zero, Offset(-900f, -5000f), w, h))
        // inside the margin is untouched
        assertEquals(Offset(200f, 300f), ZoomMath.nextOffset(2f, Offset(100f, 200f), Offset(100f, 100f), w, h))
    }

    @Test
    fun `double tap zooms towards the tapped point`() {
        // tapping right of centre shifts the image left
        assertEquals(Offset(-150f, 0f), ZoomMath.doubleTapOffset(Offset(100f, 0f), 1f, 2.5f))
        // tapping the centre does not shift
        assertEquals(Offset.Zero, ZoomMath.doubleTapOffset(Offset.Zero, 1f, 2.5f))
        // the tapped point stays under the finger
        val tap = Offset(120f, -80f)
        val zoomed = ZoomMath.doubleTapOffset(tap, 1f, 2.5f)
        val screen = tap * 2.5f + zoomed
        assertEquals(tap.x, screen.x, 0.001f)
        assertEquals(tap.y, screen.y, 0.001f)
    }

    @Test
    fun `stepping is clamped to the list`() {
        assertEquals(1, ZoomMath.steppedIndex(0, 1, 3))
        assertEquals(2, ZoomMath.steppedIndex(1, 1, 3))
        assertEquals(2, ZoomMath.steppedIndex(2, 1, 3))
        assertEquals(0, ZoomMath.steppedIndex(0, -1, 3))
        assertEquals(0, ZoomMath.steppedIndex(0, 0, 0))
    }

    @Test
    fun `double tap toggles between reset and zoom`() {
        assertEquals(ZoomMath.DOUBLE_TAP_SCALE, ZoomMath.doubleTapTarget(1f), 0.001f)
        assertEquals(1f, ZoomMath.doubleTapTarget(ZoomMath.DOUBLE_TAP_SCALE), 0.001f)
        assertEquals(1f, ZoomMath.doubleTapTarget(3f), 0.001f)
    }
}
