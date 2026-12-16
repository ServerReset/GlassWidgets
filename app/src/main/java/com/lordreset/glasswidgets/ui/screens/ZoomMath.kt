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
     * The pan offset after a drag. Panning is only kept while zoomed in;
     * at 1x the image is reset to the centre.
     */
    fun nextOffset(scale: Float, offset: Offset, pan: Offset): Offset =
        if (scale <= 1f) Offset.Zero else offset + pan

    /** Double tap toggles between 1x (reset) and [DOUBLE_TAP_SCALE]. */
    fun doubleTapTarget(current: Float): Float =
        if (current > 1f) 1f else DOUBLE_TAP_SCALE
}
