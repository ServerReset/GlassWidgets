package com.lordreset.glasswidgets.notifications

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.lordreset.glasswidgets.audio.GlassesSpeaker
import java.util.concurrent.ConcurrentHashMap
import androidx.core.content.edit

/** Opt-in speech of incoming notifications through the glasses speakers. */
object NotificationSpeechSettings {
    private const val PREFS = "glasswidgets_notifications"
    private const val KEY_SPEAK = "speak_notifications"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SPEAK, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_SPEAK, enabled) }
    }

    fun hasListenerAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
}

/**
 * Speaks new notifications aloud when the user has enabled "Speak
 * notifications" and granted notification access. Group summaries and
 * repeated updates of the same notification are skipped.
 */
class GlassesNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        if (!sbn.isClearable) return
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        if (title.isEmpty() && text.isEmpty()) return
        val app = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault("")
        NotificationHistory.add(this, NotificationHistory.Entry(app, title, text, sbn.postTime))
        if (!NotificationSpeechSettings.isEnabled(this)) return
        val spoken = listOf(title, text).filter { it.isNotBlank() }.joinToString(". ")
        if (!shouldSpeak(sbn.key, spoken)) return
        val phrase = listOf(app, spoken).filter { it.isNotBlank() }.joinToString(". ")
        android.util.Log.d("GlassesNotif", "speaking: $phrase")
        GlassesSpeaker.sayOnce(this, phrase)
    }

    private fun shouldSpeak(key: String, text: String): Boolean {
        val now = System.currentTimeMillis()
        val previous = recent[key]
        if (previous != null && previous.second == text && now - previous.first < DEDUPE_MS) return false
        recent[key] = now to text
        return true
    }

    private companion object {
        const val DEDUPE_MS = 30_000L
        val recent = ConcurrentHashMap<String, Pair<Long, String>>()
    }
}
