package com.lordreset.glasswidgets.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** The widget's refresh chip: re-reads the glasses status and re-renders. */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        GlassesStatusWidget.refresh(context)
    }
}
