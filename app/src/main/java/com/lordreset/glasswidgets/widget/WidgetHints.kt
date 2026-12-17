package com.lordreset.glasswidgets.widget

/** Edge-state copy for the widget; pure so it can be unit tested. */
object WidgetHints {
    fun mediaHintText(hasPermission: Boolean): String =
        if (hasPermission) {
            "No imports yet. Photos and videos the glasses send appear here."
        } else {
            "Allow media access in GlassWidgets to see imports."
        }

    /** The widget's Updated line: time, glasses import count and a stale marker when old. */
    fun updatedLine(updatedLabel: String, importCount: Int, stale: Boolean): String =
        "Updated $updatedLabel" +
            (if (importCount > 0) " · $importCount from glasses" else "") +
            (if (stale) " · may be stale" else "") +
            " · Tap to open"
}
