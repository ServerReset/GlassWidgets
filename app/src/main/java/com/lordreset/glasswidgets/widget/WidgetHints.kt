package com.lordreset.glasswidgets.widget

/** Edge-state copy for the widget; pure so it can be unit tested. */
object WidgetHints {
    fun mediaHintText(hasPermission: Boolean): String =
        if (hasPermission) {
            "No imports yet. Photos and videos the glasses send appear here."
        } else {
            "Allow media access in GlassWidgets to see imports."
        }
}
