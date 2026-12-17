package com.lordreset.glasswidgets.ui.screens

import androidx.compose.ui.geometry.Offset

/**
 * Pure zoom/pan math for the media viewer, so the gesture behaviour can be
 * unit tested without a device.
 */
object ZoomMath {
    const val MAX_SCALE = 5f
    const val DOUBLE_TAP_SCALE = 2.5f

    /** The scale after a pinch, clamped to 1x..[MAX_SCALE]. */
    fun nextScale(current: Float, zoom: Float): Float =
        (current * zoom).coerceIn(1f, MAX_SCALE)

    /**
     * The pan offset after a drag, clamped so the zoomed image can never be
     * dragged completely off its viewport. Panning is only kept while zoomed
     * in; at 1x the image is reset to the centre.
     */
    fun nextOffset(
        scale: Float,
        offset: Offset,
        pan: Offset,
        widthPx: Float = Float.MAX_VALUE,
        heightPx: Float = Float.MAX_VALUE,
    ): Offset = clampOffset(offset + pan, scale, widthPx, heightPx)

    /** Keeps the offset within the margin created by the zoom. */
    fun clampOffset(offset: Offset, scale: Float, widthPx: Float, heightPx: Float): Offset {
        if (scale <= 1f) return Offset.Zero
        val maxX = (scale - 1f) * widthPx / 2f
        val maxY = (scale - 1f) * heightPx / 2f
        return Offset(
            offset.x.coerceIn(-maxX, maxX),
            offset.y.coerceIn(-maxY, maxY),
        )
    }

    /** Double tap toggles between 1x (reset) and [DOUBLE_TAP_SCALE]. */
    fun doubleTapTarget(current: Float): Float =
        if (current > 1f) 1f else DOUBLE_TAP_SCALE

    /**
     * The offset that keeps the tapped point under the finger while zooming,
     * so a double tap zooms towards what was tapped instead of the centre.
     */
    fun doubleTapOffset(tap: Offset, fromScale: Float, toScale: Float, currentOffset: Offset = Offset.Zero): Offset =
        tap - (tap - currentOffset) * (toScale / fromScale)

    /**
     * The page reached by a step (keyboard or remote): clamped to the list,
     * so pressing left at the first photo stays there.
     */
    fun steppedIndex(index: Int, delta: Int, count: Int): Int =
        if (count <= 0) 0 else (index + delta).coerceIn(0, count - 1)
}
