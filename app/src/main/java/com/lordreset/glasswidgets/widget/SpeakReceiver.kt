package com.lordreset.glasswidgets.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lordreset.glasswidgets.audio.GlassesSpeaker
import com.lordreset.glasswidgets.data.ProjectedGlassesRepository
import com.lordreset.glasswidgets.data.statusSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The widget's speak chip: reads the current glasses status aloud. */
class SpeakReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val status = ProjectedGlassesRepository(context).load()
                GlassesSpeaker.sayOnce(context, statusSpeech(status))
            } finally {
                pendingResult.finish()
            }
        }
    }
}
