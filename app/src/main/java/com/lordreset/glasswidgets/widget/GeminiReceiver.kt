package com.lordreset.glasswidgets.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lordreset.glasswidgets.gemini.GeminiLauncher

/** The widget's Gemini chip: opens the Gemini app (intelligence lives there, not in the eyewear). */
class GeminiReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        GeminiLauncher.ask(context, null)
    }
}
